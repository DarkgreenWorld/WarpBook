/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.util;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.warps.WarpLocus;
import com.panicnot42.warp_book.warps.WarpPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

import org.jetbrains.annotations.NotNull;

public class WarpUtils {
    public static @NotNull ItemStack bindItemStackToLocation(@NotNull ItemStack stack, @NotNull String name, @NotNull Player player)
    {
        BlockPos p = player.getOnPos().above();
        return bindItemStackToLocation(stack, name, GlobalPos.of(player.level().dimension(), p));
    }

    public static @NotNull ItemStack bindItemStackToLocation(@NotNull ItemStack stack, @NotNull String name, @NotNull GlobalPos pos) 
    {
        setTargetPos(stack, pos);
        setNameInBook(stack, name);
        return stack;
    }

    public static @NotNull ItemStack bindItemStackToPlayer(@NotNull ItemStack stack, @NotNull Player toPlayer)
    {
        setTargetUUID(stack, toPlayer.getUUID());
        setNameInBook(stack, toPlayer.getGameProfile().getName());
        return stack;
    }

    public static @NotNull String getNameInBook(@NotNull ItemStack stack)
    {
        CompoundTag tag = stack.getTag();
        if (tag == null)
            return "";
        return tag.getString(tag.contains(Database.TAG_NAME_IN_BOOK, Tag.TAG_STRING) ? Database.TAG_NAME_IN_BOOK : Database.LEGACY_TAG_NAME_IN_BOOK);
    }

    public static @NotNull ItemStack upgradePage(@NotNull ItemStack stack)
    {
        CompoundTag tag = stack.getTag();
        if (stack.isEmpty() || tag == null || !tag.contains(Database.LEGACY_TAG_NAME_IN_BOOK) && !tag.contains(Database.LEGACY_TAG_TARGET_POS)
                && !tag.contains(Database.LEGACY_TAG_TARGET_UUID) && !tag.contains(Database.TAG_TARGET_UUID, Tag.TAG_STRING))
            return stack;

        ItemStack page = stack.copy();
        String name = getNameInBook(stack);
        if (!name.isEmpty())
            setNameInBook(page, name);
        GlobalPos pos = WarpLocus.getGlobalPos(stack);
        if (pos != null)
            setTargetPos(page, pos);
        UUID uuid = WarpPlayer.getTargetUUID(stack);
        if (uuid != null)
            setTargetUUID(page, uuid);
        return page;
    }

    private static void setNameInBook(@NotNull ItemStack stack, @NotNull String name)
    {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(Database.TAG_NAME_IN_BOOK, name);
        tag.remove(Database.LEGACY_TAG_NAME_IN_BOOK);
    }

    private static void setTargetPos(@NotNull ItemStack stack, @NotNull GlobalPos pos)
    {
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).result().ifPresent(posTag ->
        {
            CompoundTag tag = stack.getOrCreateTag();
            tag.put(Database.TAG_TARGET_POS, posTag);
            tag.remove(Database.LEGACY_TAG_TARGET_POS);
        });
    }

    private static void setTargetUUID(@NotNull ItemStack stack, @NotNull UUID uuid)
    {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putUUID(Database.TAG_TARGET_UUID, uuid);
        tag.remove(Database.LEGACY_TAG_TARGET_UUID);
    }
}