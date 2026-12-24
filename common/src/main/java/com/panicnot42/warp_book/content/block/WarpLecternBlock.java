/**
 * @author DarkgreenWorld, Claude Opus 5.5
 * Created at: 2026.10.10
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.block;

import com.mojang.serialization.MapCodec;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

// Shapes, redstone and comparator copy the vanilla lectern, without being one for villagers or other mods
public class WarpLecternBlock extends HorizontalDirectionalBlock implements EntityBlock
{
	public static final MapCodec<WarpLecternBlock> CODEC = simpleCodec(WarpLecternBlock::new);
	private static final VoxelShape SHAPE_COLLISION = Shapes.or(Block.column(16.0, 0.0, 2.0), Block.column(8.0, 2.0, 14.0));
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(
			Shapes.or(
					Block.boxZ(16.0, 10.0, 14.0, 1.0, 5.333333),
					Block.boxZ(16.0, 12.0, 16.0, 5.333333, 9.666667),
					Block.boxZ(16.0, 14.0, 18.0, 9.666667, 14.0),
					SHAPE_COLLISION
			)
	);

	public WarpLecternBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BlockStateProperties.POWERED, false));
	}

	@Override
	protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec()
	{
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder)
	{
		builder.add(FACING, BlockStateProperties.POWERED);
	}

	@Override
	public BlockState getStateForPlacement(@NotNull BlockPlaceContext context)
	{
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context)
	{
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context)
	{
		return SHAPE_COLLISION;
	}

	@Override
	protected @NotNull VoxelShape getOcclusionShape(@NotNull BlockState state)
	{
		return SHAPE_COLLISION;
	}

	@Override
	protected boolean useShapeForLightOcclusion(@NotNull BlockState state)
	{
		return true;
	}

	@Override
	protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type)
	{
		return false;
	}

	@Override
	protected boolean isSignalSource(@NotNull BlockState state)
	{
		return true;
	}

	@Override
	protected int getSignal(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Direction direction)
	{
		return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
	}

	// Strong power only reaches the block below
	@Override
	protected int getDirectSignal(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Direction direction)
	{
		return direction == Direction.UP && state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
	}

	// Ends the pulse that LecternBlock.signalPageChange started when a page was turned
	@Override
	protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random)
	{
		level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, false), Block.UPDATE_ALL);
		level.updateNeighborsAt(pos.below(), this);
	}

	@Override
	protected void affectNeighborsAfterRemoval(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, boolean movedByPiston)
	{
		if (state.getValue(BlockStateProperties.POWERED))
			level.updateNeighborsAt(pos.below(), this);
	}

	@Override
	protected boolean hasAnalogOutputSignal(@NotNull BlockState state)
	{
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Direction direction)
	{
		return level.getBlockEntity(pos) instanceof WarpLecternBlockEntity lectern ? lectern.getRedstoneSignal() : 0;
	}

	@Override
	public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state)
	{
		return new WarpLecternBlockEntity(pos, state);
	}

	// Pages that came from crafting have no owner yet, so they go to whoever places the lectern
	@Override
	public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack)
	{
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer instanceof Player player && !stack.has(Registration.DataComponentRegistry.PAGE_OWNERS.get()) && level.getBlockEntity(pos) instanceof WarpLecternBlockEntity lectern)
			lectern.updateOwners(player, ItemContainerContents.EMPTY);
	}
}