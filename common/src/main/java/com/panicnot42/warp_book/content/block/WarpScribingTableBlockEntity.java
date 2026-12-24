/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2016-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.block;

import com.panicnot42.warp_book.registration.Registration.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

public class WarpScribingTableBlockEntity extends BlockEntity
{
	// Template, unbound pages and the empty cover
	public final SimpleContainer items = new SimpleContainer(3)
	{
		@Override
		public void setChanged()
		{
			super.setChanged();
			WarpScribingTableBlockEntity.this.setChanged();
		}
	};

	public WarpScribingTableBlockEntity(BlockPos pos, BlockState state)
	{
		super(BlockEntityRegistry.WARP_SCRIBING_TABLE.get(), pos, state);
	}

	@Override
	protected void loadAdditional(@NotNull ValueInput input)
	{
		super.loadAdditional(input);
		ContainerHelper.loadAllItems(input, items.getItems());
	}

	@Override
	protected void saveAdditional(@NotNull ValueOutput output)
	{
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items.getItems());
	}

	@Override
	public void preRemoveSideEffects(@NotNull BlockPos pos, @NotNull BlockState state)
	{
		if (level != null)
			Containers.dropContents(level, pos, items);
	}
}
