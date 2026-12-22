/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.util;

import com.panicnot42.warp_book.Database;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class WarpUtils
{
	public static @NotNull ItemStack bindItemStackToLocation(@NotNull ItemStack stack, @NotNull String name, @NotNull Player player)
	{
		BlockPos p = player.getOnPos().above();
		setPosition(stack, GlobalPos.of(player.level().dimension(), p));
		setName(stack, name);
		return stack;
	}

	public static @NotNull ItemStack bindItemStackToLocation(@NotNull ItemStack stack, @NotNull String name, @NotNull GlobalPos pos)
	{
		setPosition(stack, pos);
		setName(stack, name);
		return stack;
	}

	public static @NotNull ItemStack bindItemStackToPlayer(@NotNull ItemStack stack, @NotNull Player toPlayer)
	{
		setPlayer(stack, toPlayer.getUUID());
		setName(stack, toPlayer.getGameProfile().getName());
		return stack;
	}

	public static @NotNull ItemStack upgradePage(@NotNull ItemStack stack)
	{
		CompoundTag tag = stack.getTag();
		if (stack.isEmpty() || tag == null || !tag.contains(Database.LEGACY_TAG_NAME_IN_BOOK) && !tag.contains(Database.LEGACY_TAG_TARGET_POS)
				&& !tag.contains(Database.LEGACY_TAG_TARGET_UUID) && !tag.contains(Database.TAG_PLAYER_UUID, Tag.TAG_STRING))
			return stack;

		ItemStack page = stack.copy();
		String name = getName(stack);
		if (!name.isEmpty())
			setName(page, name);
		GlobalPos pos = getPosition(stack);
		if (pos != null)
			setPosition(page, pos);
		UUID player = getPlayer(stack);
		if (player != null)
			setPlayer(page, player);
		return page;
	}

	public static boolean hasPosition(@NotNull ItemStack stack)
	{
		return getPosition(stack) != null;
	}

	public static @Nullable GlobalPos getPosition(@NotNull ItemStack stack)
	{
		CompoundTag tag = stack.getTag();
		if (tag == null)
			return null;
		GlobalPos current = GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.getCompound(Database.TAG_COORDINATES)).result().orElse(null);
		if (current != null)
			return current;

		CompoundTag pos = tag.getCompound(Database.LEGACY_TAG_TARGET_POS);
		ResourceLocation dimension = ResourceLocation.tryParse(pos.getString("dimension"));
		if (dimension == null || !pos.contains("x") || !pos.contains("y") || !pos.contains("z") || !pos.contains("dimension"))
			return null;
		return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), new BlockPos(pos.getInt("x"), pos.getInt("y"), pos.getInt("z")));
	}

	public static void setPosition(@NotNull ItemStack stack, @NotNull GlobalPos pos)
	{
		GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).result().ifPresent(posTag ->
		{
			CompoundTag tag = stack.getOrCreateTag();
			tag.put(Database.TAG_COORDINATES, posTag);
			tag.remove(Database.LEGACY_TAG_TARGET_POS);
		});
	}

	public static boolean hasName(@NotNull ItemStack stack)
	{
		return !getName(stack).isEmpty();
	}

	public static @NotNull String getName(@NotNull ItemStack stack)
	{
		CompoundTag tag = stack.getTag();
		if (tag == null)
			return "";
		return tag.getString(tag.contains(Database.TAG_NAME_IN_BOOK, Tag.TAG_STRING) ? Database.TAG_NAME_IN_BOOK : Database.LEGACY_TAG_NAME_IN_BOOK);
	}

	public static void setName(@NotNull ItemStack stack, @NotNull String name)
	{
		CompoundTag tag = stack.getOrCreateTag();
		tag.putString(Database.TAG_NAME_IN_BOOK, name);
		tag.remove(Database.LEGACY_TAG_NAME_IN_BOOK);
	}

	public static boolean hasPlayer(@NotNull ItemStack stack)
	{
		return getPlayer(stack) != null;
	}

	public static @Nullable UUID getPlayer(@NotNull ItemStack stack)
	{
		CompoundTag tag = stack.getTag();
		if (tag == null)
			return null;
		if (tag.hasUUID(Database.TAG_PLAYER_UUID))
			return tag.getUUID(Database.TAG_PLAYER_UUID);
		if (tag.hasUUID(Database.LEGACY_TAG_TARGET_UUID))
			return tag.getUUID(Database.LEGACY_TAG_TARGET_UUID);
		try
		{
			return UUID.fromString(tag.getString(Database.TAG_PLAYER_UUID));
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}

	public static void setPlayer(@NotNull ItemStack stack, @NotNull UUID player)
	{
		CompoundTag tag = stack.getOrCreateTag();
		tag.putUUID(Database.TAG_PLAYER_UUID, player);
		tag.remove(Database.LEGACY_TAG_TARGET_UUID);
	}
}
