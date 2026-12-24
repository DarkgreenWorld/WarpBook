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
import com.panicnot42.warp_book.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class WarpDrive
{
	
	// Returns true once the player has been moved to the target
	public boolean processWarp(@NotNull Player player, @NotNull GlobalPos globalPos) {
		if (globalPos == null || globalPos.pos() == null) {
			player.displayClientMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION), false);
			return false;
		}

		Level level = player.level();
		S2CPacketEffect oldDim = new S2CPacketEffect(false, (float) player.getX(), (float) player.getY(), (float) player.getZ());
		S2CPacketEffect newDim = new S2CPacketEffect(true, globalPos.pos().getX(), globalPos.pos().getY(), globalPos.pos().getZ());
		Vec3 oldPoint = player.position();

		boolean sameDim = level.dimension().equals(globalPos.dimension());
		boolean warped = false;

		if (!level.isClientSide()) {
			ServerLevel serverLevel = level.getServer().getLevel(globalPos.dimension());
			if (serverLevel != null) {
				// The departure effect is sent before the teleport so the warping player still sees it
				NetworkEngine.sendToPlayerNear((ServerLevel) level, null, oldPoint, 64, oldDim);
				warped = teleportToPos(player, serverLevel, globalPos.pos().getCenter(), null);
				NetworkEngine.sendToPlayerNear(serverLevel, null, globalPos.pos().getCenter(), 64, newDim);
			} else {
				player.displayClientMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION), false);
				return false;
			}
		}

		double distance;
		if (!sameDim) {
			distance = Double.POSITIVE_INFINITY;
		} else {
			distance = oldPoint.distanceTo(globalPos.pos().getCenter());
		}

		player.causeFoodExhaustion((float)calculateExhaustion(player.level().getDifficulty(), distance));
		return warped;
	}

	// Creative players warp for free and a warp across dimensions costs three times as much
	public static int experienceCost(@NotNull Player player, @NotNull GlobalPos target)
	{
		if (player.getAbilities().instabuild)
			return 0;
		boolean sameDim = player.level().dimension().equals(target.dimension());
		return sameDim ? Database.experienceCost : Database.experienceCost * Database.CROSS_DIMENSION_EXPERIENCE_MULTIPLIER;
	}

	// Player.totalExperience misses levels spent on enchanting so the total is rebuilt from the level
	public static int totalExperience(@NotNull Player player)
	{
		int level = player.experienceLevel;
		double points = level <= 16 ? level * level + 6 * level
				: level <= 31 ? 2.5 * level * level - 40.5 * level + 360
				: 4.5 * level * level - 162.5 * level + 2220;
		return (int) Math.min(Integer.MAX_VALUE, points + Math.round(player.experienceProgress * player.getXpNeededForNextLevel()));
	}

	private static boolean teleportToPos(
			Player target,
			ServerLevel level,
			@NotNull Vec3 position,
			@Nullable Vec2 rotation
	)
	{
		if (rotation == null)
		{
			return performTeleport(target, level, position.x, position.y, position.z, target.getYRot(), target.getXRot());
		}
		else
		{
			return performTeleport(target, level, position.x, position.y, position.z, rotation.y, rotation.x);
		}
	}

	private static boolean performTeleport(
			Player player,
			ServerLevel level,
			double x,
			double y,
			double z,
			float yaw,
			float pitch
	)
	{
		Vec3 target = Services.PLATFORM.fireTeleportEvent(player, x, y, z);
		if (target == null)
		{
			return false;
		}
		x = target.x;
		y = target.y;
		z = target.z;

		BlockPos blockpos = BlockPos.containing(x, y, z);
		if (!Level.isInSpawnableBounds(blockpos))
			player.displayClientMessage(Component.translatable(Database.MESSAGE_ERROR_INVALID_POSITION), false);
		else {
			float f = Mth.wrapDegrees(yaw);
			float f1 = Mth.wrapDegrees(pitch);
			if (player.teleportTo(level, x, y, z, EnumSet.noneOf(Relative.class), f, f1, true))
			{

				player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
				player.setOnGround(true);
				return true;
			}
		}
		return false;
	}

	private static double calculateExhaustion(@NotNull Difficulty difficultySetting, double distance)
	{
		
		distance = Mth.clamp(distance, Database.minExhaustionDistance, Database.maxExhaustionDistance);
		double distanceFactor = distance * Database.distanceCoefficient;
		
		double scale = switch (difficultySetting)
		{
            case EASY -> 1.0d;
            case NORMAL -> 1.5d;
            case HARD -> 2.0d;
            case PEACEFUL -> 0.0d;
        };

        return Database.exhaustionCoefficient * scale * distanceFactor;
	}
	
}
