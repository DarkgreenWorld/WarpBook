/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.block;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class WarpPadBlockEntity extends BlockEntity
{
	private ItemStack page = ItemStack.EMPTY;	private @Nullable UUID warpingPlayer;
	private int countDown;

	public WarpPadBlockEntity(BlockPos pos, BlockState state)
	{
		super(Registration.BlockEntityRegistry.WARP_PAD.get(), pos, state);
	}

	public @NotNull ItemStack getPage()
	{
		return page;
	}

	// Clients get the new page too because the pad color depends on it
	public void setPage(@NotNull ItemStack page)
	{
		this.page = page;
		resetCountdown();
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	public boolean isWarping(@NotNull Player player)
	{
		return player.getUUID().equals(warpingPlayer);
	}

	public void startCountdown(@NotNull Player player, int ticks)
	{
		warpingPlayer = player.getUUID();
		countDown = ticks;
	}

	public int tickCountdown()
	{
		int remaining = countDown;
		if (remaining > 0)
			countDown--;
		else
			resetCountdown();
		return remaining;
	}

	public void resetCountdown()
	{
		warpingPlayer = null;
		countDown = 0;
	}

	@Override
	protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries)
	{
		super.loadAdditional(tag, registries);
		page = tag.read(Database.TAG_PAGE, ItemStack.OPTIONAL_CODEC, registries.createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY);
		// A page that arrives on the client repaints the pad
		if (level != null && level.isClientSide())
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries)
	{
		super.saveAdditional(tag, registries);
		tag.store(Database.TAG_PAGE, ItemStack.OPTIONAL_CODEC, registries.createSerializationContext(NbtOps.INSTANCE), page);
	}

	@Override
	public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries)
	{
		return saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
