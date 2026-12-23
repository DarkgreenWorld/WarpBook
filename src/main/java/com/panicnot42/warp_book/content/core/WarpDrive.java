/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.core;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.network.NetworkEngine;
import com.panicnot42.warp_book.content.network.packet.S2CPacketEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class WarpDrive {

    public boolean processWarp(Player player, GlobalPos globalPos) {

        if (globalPos == null || globalPos.pos() == null) {
            player.sendSystemMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION));
            return false;
        }

        Level level = player.level();

        if (level.isClientSide()) {
            return false;
        }

        ServerLevel currentLevel = (ServerLevel) level;
        ServerLevel targetLevel = currentLevel.getServer().getLevel(globalPos.dimension());

        if (targetLevel == null) {
            player.sendSystemMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION));
            return false;
        }

        Vec3 oldPos = player.position();
        Vec3 newPos = globalPos.pos().getCenter();

        NetworkEngine.sendToTracking(
                new S2CPacketEffect(false, (float)oldPos.x, (float)oldPos.y, (float)oldPos.z),
                currentLevel,
                BlockPos.containing(oldPos),
                64
        );

        boolean sameDim = currentLevel.dimension().equals(globalPos.dimension());
        boolean warped = teleport(player, targetLevel, newPos);

        NetworkEngine.sendToTracking(
                new S2CPacketEffect(true, (float)newPos.x, (float)newPos.y, (float)newPos.z),
                targetLevel,
                BlockPos.containing(newPos),
                64
        );

        double distance;

        if (sameDim) {
            distance = oldPos.distanceTo(newPos);
        } else {
            distance = Double.POSITIVE_INFINITY;
        }

        player.causeFoodExhaustion((float) calculateExhaustion(player.level().getDifficulty(), distance));
        return warped;
    }

    public static int experienceCost(Player player, GlobalPos target) {
        if (player.getAbilities().instabuild)
            return 0;
        boolean sameDim = player.level().dimension().equals(target.dimension());
        return sameDim ? Database.experienceCost : Database.experienceCost * Database.CROSS_DIMENSION_EXPERIENCE_MULTIPLIER;
    }

    public static int totalExperience(Player player) {
        int level = player.experienceLevel;
        double points = level <= 16 ? level * level + 6 * level
                : level <= 31 ? 2.5 * level * level - 40.5 * level + 360
                : 4.5 * level * level - 162.5 * level + 2220;
        return (int) Math.min(Integer.MAX_VALUE, points + Math.round(player.experienceProgress * player.getXpNeededForNextLevel()));
    }

    private static boolean teleport(Player player, ServerLevel level, Vec3 pos) {
        return performTeleport(player, level, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
    }

    private static boolean performTeleport(
            Player player,
            ServerLevel level,
            double x,
            double y,
            double z,
            float yaw,
            float pitch
    ) {
        BlockPos blockPos = BlockPos.containing(x, y, z);

        if (!Level.isInSpawnableBounds(blockPos)) {
            player.sendSystemMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION));
            return false;
        }

        float yRot = Mth.wrapDegrees(yaw);
        float xRot = Mth.wrapDegrees(pitch);

        if (player.teleportTo(level, x, y, z, EnumSet.noneOf(RelativeMovement.class), yRot, xRot)) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            player.setOnGround(true);
            return true;
        }
        return false;
    }

    private static double calculateExhaustion(Difficulty difficulty, double distance) {

        distance = Mth.clamp(distance, Database.minExhaustionDistance, Database.maxExhaustionDistance);
        double distanceFactor = distance * Database.distanceCoefficient;

        double scale = switch (difficulty) {
            case EASY -> 1.0d;
            case NORMAL -> 1.5d;
            case HARD -> 2.0d;
            case PEACEFUL -> 0.0d;
        };

        return Database.exhaustionCoefficient * scale * distanceFactor;
    }
}