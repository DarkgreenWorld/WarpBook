/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.item;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.client.ClientHooks;
import com.panicnot42.warp_book.content.core.WarpColors;
import com.panicnot42.warp_book.content.gui.inventory.MenuWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.container.ContainerWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.container.ContainerWarpBookSpecial;
import com.panicnot42.warp_book.platform.Services;
import com.panicnot42.warp_book.registration.Registration;
import com.panicnot42.warp_book.content.core.IDeclareWarp;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import com.mojang.datafixers.util.Pair;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class WarpBookItem extends Item implements IColorable, Registration.ItemRegistry.IMustBeAddedToCreative
{
	
	public WarpBookItem(@NotNull Item.Properties props)
	{
		super(props.stacksTo(1).
				component(DataComponents.CONTAINER, ItemContainerContents.EMPTY).
				component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true)).
				component(Registration.DataComponentRegistry.WARP_BOOK_DEATHLY.get(), 0));
	}

	@Override
	public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity)
	{
		return 1;
	}

	@Override
	public @NotNull InteractionResult use(
			@NotNull Level level,
			@NotNull Player player,
			@NotNull InteractionHand usedHand)
	{
		ItemStack itemStack = player.getItemInHand(usedHand);

		if (player.isCrouching())
		{
			if (player instanceof ServerPlayer serverPlayer)
				Services.PLATFORM.openMenu(serverPlayer, new MenuProvider()
				{
					@Override
					public @NotNull Component getDisplayName()
					{
						return itemStack.getHoverName();
					}

					@Override
					public @NotNull MenuWarpBook createMenu(int containerId, @NotNull Inventory playerInventory, @NotNull Player player)
					{
						return new MenuWarpBook(containerId, playerInventory, new ContainerWarpBook(itemStack), new ContainerWarpBookSpecial(itemStack));
					}
				}, Pair.of(itemStack, false), MenuWarpBook.OPENING_DATA);
		}
		else
		{
			if (level.isClientSide())
				ClientHooks.openWarpBookGui(player, usedHand);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(
			@NotNull ItemStack stack,
			@NotNull TooltipContext context,
			@NotNull TooltipDisplay tooltipDisplay,
			@NotNull Consumer<Component> tooltipAdder,
			@NotNull TooltipFlag tooltipFlag)
	{
		int amount = countNonEmptyAmount(WarpBookItem.getContent(stack).nonEmptyItemCopyStream().collect(Collectors.toList()));

		tooltipAdder.accept(Component.translatable(Database.GUI_TEXT_WARP_BOOK_TOOLTIP, amount));
	}

	public static @NotNull ItemContainerContents getContent(@NotNull ItemStack stack)
	{
		return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
	}

	public static void setWarpBookContent(@NotNull ItemStack stack, @NotNull ItemContainerContents content)
	{
		stack.set(DataComponents.CONTAINER, content);
	}

	public static int getCopyCost(@NotNull ItemStack book, @NotNull Player player) {
		return getContent(book).nonEmptyItemCopyStream().filter(page -> WarpItem.canCopy(page, player)).mapToInt(ItemStack::getCount).sum();
	}

	public static int getListPageCount(@NotNull ItemStack book)
	{
		long warps = getContent(book).nonEmptyItemCopyStream().filter(stack -> stack.getItem() instanceof IDeclareWarp).count();
		return Math.max(1, (int) ((warps + Database.WARPS_PER_PAGE - 1) / Database.WARPS_PER_PAGE));
	}

	// A new book with only the cloneable pages, each in the same slot as before
	public static @NotNull ItemStack copyBook(@NotNull ItemStack book, @NotNull Player player)
	{
		NonNullList<ItemStack> pages = NonNullList.withSize(54, ItemStack.EMPTY);
		getContent(book).copyInto(pages);
		pages.replaceAll(page -> WarpItem.canCopy(page, player) ? page : ItemStack.EMPTY);
		ItemStack copy = new ItemStack(Registration.ItemRegistry.WARP_BOOK.get());
		setWarpBookContent(copy, ItemContainerContents.fromItems(pages));
		return copy;
	}

	public static int getRespawnsLeft(@NotNull ItemStack item)
	{
		return item.getOrDefault(Registration.DataComponentRegistry.WARP_BOOK_DEATHLY.get(), 0);
	}
	
	public static void setRespawnsLeft(@NotNull ItemStack item, int deaths)
	{
		if (item.has(Registration.DataComponentRegistry.WARP_BOOK_DEATHLY.get()))
			item.set(Registration.DataComponentRegistry.WARP_BOOK_DEATHLY.get(), deaths);
	}
	
	public static void decrRespawnsLeft(ItemStack item)
	{
		setRespawnsLeft(item, getRespawnsLeft(item) - 1);
	}
	
	@Override
	public int getColor(ItemStack stack, int tintIndex)
	{
        return switch (tintIndex)
		{
            case 0 -> WarpColors.LEATHER.getColor();
            case 1 -> WarpColors.UNBOUND.getColor();
            default -> 0xFFFFFFFF;
        };
	}

	@Override
	public boolean addToCreative()
	{
		return true;
	}

	public static boolean inventoryIsEmpty(@NotNull List<ItemStack> list)
	{
		for (ItemStack stack : list)
			if (!stack.isEmpty())
				return false;
		return true;
	}

	public static int countNonEmptyAmount(@NotNull List<ItemStack> list)
	{
		int q = 0;

		for (ItemStack stack : list)
			if (!stack.isEmpty())
				q++;
		return q;
	}
}
