/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2016-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.block;

import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class WarpScribingTableBlockEntity extends BlockEntity
{
	// Template, unbound pages and the empty cover
	public final SimpleContainer items = new SimpleContainer(3);

	public WarpScribingTableBlockEntity(BlockPos pos, BlockState state)
	{
		super(Registration.BlockEntityRegistry.WARP_SCRIBING_TABLE.get(), pos, state);
		items.addListener(container -> setChanged());
	}

	@Override
	protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries)
	{
		super.loadAdditional(tag, registries);
		ContainerHelper.loadAllItems(tag, items.getItems(), registries);
	}

	@Override
	protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries)
	{
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, items.getItems(), registries);
	}

	@Override
	public void preRemoveSideEffects(@NotNull BlockPos pos, @NotNull BlockState state)
	{
		if (level != null)
			Containers.dropContents(level, pos, items);
	}
}
