/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.block;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.core.WarpColors;
import com.panicnot42.warp_book.content.core.WarpDrive;
import com.panicnot42.warp_book.content.item.WarpItem;
import com.panicnot42.warp_book.content.item.WarpPageItem;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class WarpPadBlock extends Block implements EntityBlock
{
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);
	private static final int EMPTY_COLOR = 0xFF888888;

	public WarpPadBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context)
	{
		return SHAPE;
	}

	@Override
	public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state)
	{
		return new WarpPadBlockEntity(pos, state);
	}

	// A bound page replaces whatever page the pad held before
	@Override
	public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (!(stack.getItem() instanceof WarpPageItem page) || !page.hasValidData(stack))
			return InteractionResult.PASS;
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WarpPadBlockEntity pad)
		{
			pad.setPage(stack.copyWithCount(1));
			if (!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		return InteractionResult.sidedSuccess(level.isClientSide());
	}

	// A warp made during movement packet handling can be undone so the pad warps from its tick
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type)
	{
		if (level.isClientSide() || type != Registration.BlockEntityRegistry.WARP_PAD.get())
			return null;
		return (tickLevel, pos, tickState, pad) -> warpPlayersOn(tickLevel, pos, (WarpPadBlockEntity) pad);
	}

	private static void warpPlayersOn(@NotNull Level level, @NotNull BlockPos pos, @NotNull WarpPadBlockEntity pad)
	{
		if (!(pad.getPage().getItem() instanceof WarpItem item))
			return;
		for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos), EntitySelector.NO_SPECTATORS))
		{
			if (player.isOnPortalCooldown())
				continue;
			// The portal cooldown keeps a page that fails from repeating its message every tick
			player.setPortalCooldown();
			GlobalPos target = item.getWaypoint(player, pad.getPage());
			int cost = WarpDrive.experienceCost(player, target);
			if (cost > WarpDrive.totalExperience(player))
				player.sendSystemMessage(Component.translatable(Database.MESSAGE_ERROR_NOT_ENOUGH_EXPERIENCE, cost));
			else if (Database.warpDrive.processWarp(player, target) && cost > 0)
				player.giveExperiencePoints(-cost);
		}
	}

	// The pearl shows the page color and the shine its highlight but an empty pad stays grey
	public static int getColor(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex)
	{
		WarpColors colors = level != null && pos != null && level.getBlockEntity(pos) instanceof WarpPadBlockEntity pad && pad.getPage().getItem() instanceof WarpItem item
				? item.getWarpColor()
				: WarpColors.UNBOUND;
		if (colors == WarpColors.UNBOUND)
			return EMPTY_COLOR;
		return tintIndex == 0 ? colors.getColor() : colors.getSpecColor();
	}
}
