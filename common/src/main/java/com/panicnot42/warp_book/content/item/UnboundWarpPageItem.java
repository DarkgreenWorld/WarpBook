/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.item;

import com.panicnot42.warp_book.client.ClientHooks;
import com.panicnot42.warp_book.content.core.WarpColors;
import com.panicnot42.warp_book.registration.Registration;
import com.panicnot42.warp_book.util.WarpUtils;
import com.panicnot42.warp_book.warps.Warp;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class UnboundWarpPageItem extends WarpItem
{

	public UnboundWarpPageItem(@NotNull Item.Properties props) {
		super(props.stacksTo(64));
	}

	@Override
	public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity)
	{
		return 1;
	}

	@Override
	public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand)
	{
		ItemStack stack = player.getItemInHand(usedHand);

		if (player.isCrouching())
		{
			if(!level.isClientSide())
			{
				ItemStack newPage = WarpUtils.bindItemStackToPlayer(new ItemStack(Registration.ItemRegistry.WARP_PAGE_ITEM_PLAYER.get()), player);
				if(newPage == null || newPage.isEmpty())
				{
					return InteractionResult.FAIL;
				}
				
				if (!player.addItem(newPage))
				{
					ItemEntity entityItem = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), newPage);
					player.level().addFreshEntity(entityItem);
				}
				if(!player.isCreative()) stack.shrink(1);
			}
			return InteractionResult.SUCCESS;
		}
		else
		{
			if (level.isClientSide())
				ClientHooks.openLocationNameGui(player, usedHand);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull TooltipDisplay tooltipDisplay, @NotNull Consumer<Component> tooltipAdder, @NotNull TooltipFlag tooltipFlag)
	{
	}

	@Override
	public boolean canGoInBook()
	{
		return false;
	}

	@Override
	public int getColor(@NotNull ItemStack stack, int tintIndex)
	{
		return switch (tintIndex)
		{
			case 0 -> pageColor();
			default -> 0xFFFFFFFF;
		};
	}

	public int pageColor()
	{
		return WarpColors.UNBOUND.getColor();
	}

	@Override
	public UnboundWarpPageItem setWarp(Warp warp)
	{
		return (UnboundWarpPageItem) super.setWarp(warp);
	}

	@Override
	public UnboundWarpPageItem setCloneable(boolean is)
	{
		return (UnboundWarpPageItem) super.setCloneable(is);
	}
}
