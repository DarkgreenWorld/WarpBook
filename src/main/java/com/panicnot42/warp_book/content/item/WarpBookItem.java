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
import com.panicnot42.warp_book.content.core.IDeclareWarp;
import com.panicnot42.warp_book.content.core.WarpColors;
import com.panicnot42.warp_book.content.gui.inventory.MenuWarpBook;
import com.panicnot42.warp_book.registration.Registration;
import com.panicnot42.warp_book.util.WarpUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class WarpBookItem extends Item implements IColorable, Registration.ItemRegistry.IMustBeAddedToCreative
{
	
	public WarpBookItem()
	{
		super(new Item.Properties().stacksTo(1));
	}

	@Override
	public int getUseDuration(@NotNull ItemStack stack)
	{
		return 1;
	}

	@Override
	public @NotNull InteractionResultHolder<ItemStack> use(
			@NotNull Level level,
			@NotNull Player player,
			@NotNull InteractionHand usedHand)
	{
		ItemStack itemStack = player.getItemInHand(usedHand);

		if (player.isCrouching())
		{
			if (player instanceof ServerPlayer serverPlayer)
				MenuWarpBook.open(serverPlayer, itemStack.getHoverName(), itemStack, null, false);
		}
		else
		{
			if (level.isClientSide())
				ClientHooks.openWarpBookGui(player, usedHand);
		}

		return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide());
	}

	@Override
	public @NotNull InteractionResult useOn(@NotNull UseOnContext context)
	{
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.LECTERN) && LecternBlock.tryPlaceBook(context.getPlayer(), level, pos, state, context.getItemInHand()) ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
	}

	@Override
	public void appendHoverText(
			@NotNull ItemStack stack,
			@Nullable Level level,
			@NotNull List<Component> tooltipComponents,
			@NotNull TooltipFlag tooltipFlag)
	{
		int amount = countNonEmptyAmount(WarpBookItem.getContent(stack));

		tooltipComponents.add(Component.translatable(Database.GUI_TEXT_WARP_BOOK_TOOLTIP, amount));
	}

	public static @NotNull NonNullList<ItemStack> getContent(@NotNull ItemStack stack)
	{
		NonNullList<ItemStack> items = NonNullList.create();
		items.addAll(Collections.nCopies(54, ItemStack.EMPTY));
		CompoundTag tag = stack.getTag();
		if (tag == null)
			return items;

		List<ItemStack> displaced = new ArrayList<>();
		for (ListTag pages : List.of(
				tag.getCompound(Database.TAG_INVENTORY).getList("Items", Tag.TAG_COMPOUND),
				tag.getCompound(Database.LEGACY_TAG_WARP_BOOK_CONTENT).getList("Items", Tag.TAG_COMPOUND),
				tag.getList(Database.LEGACY_TAG_WARP_BOOK_CONTENT, Tag.TAG_COMPOUND)))
		{
			for (int i = 0; i < pages.size(); i++)
			{
				CompoundTag pageTag = pages.getCompound(i);
				ItemStack page = WarpUtils.upgradePage(ItemStack.of(pageTag));
				int slot = pageTag.contains("Slot") ? pageTag.getInt("Slot") : i;
				if (page.isEmpty())
					continue;
				if (slot >= 0 && slot < items.size() && items.get(slot).isEmpty())
					items.set(slot, page);
				else
					displaced.add(page);
			}
		}

		for (ItemStack page : displaced)
		{
			int slot = items.indexOf(ItemStack.EMPTY);
			if (slot >= 0)
				items.set(slot, page);
			else
				items.add(page);
		}
		return items;
	}

	public static void setContent(@NotNull ItemStack stack, @NotNull NonNullList<ItemStack> items)
	{
		NonNullList<ItemStack> pages = items.stream().map(WarpUtils::upgradePage).collect(Collectors.toCollection(NonNullList::create));
		CompoundTag tag = stack.getOrCreateTag();
		tag.put(Database.TAG_INVENTORY, ContainerHelper.saveAllItems(new CompoundTag(), pages));
		tag.remove(Database.LEGACY_TAG_WARP_BOOK_CONTENT);
		if (tag.contains(Database.LEGACY_TAG_RESPAWNS))
			setRespawnsLeft(stack, getRespawnsLeft(stack));
	}

	public static int getCopyCost(@NotNull ItemStack book, @NotNull Player player)
	{
		return getContent(book).stream().filter(page -> WarpItem.canCopy(page, player)).mapToInt(ItemStack::getCount).sum();
	}

	public static int getListPageCount(@NotNull ItemStack book)
	{
		long warps = getContent(book).stream().filter(stack -> stack.getItem() instanceof IDeclareWarp).count();
		return Math.max(1, (int) ((warps + Database.WARPS_PER_PAGE - 1) / Database.WARPS_PER_PAGE));
	}

	public static @NotNull ItemStack copyBook(@NotNull ItemStack book, @NotNull Player player)
	{
		NonNullList<ItemStack> pages = getContent(book);
		pages.replaceAll(page -> WarpItem.canCopy(page, player) ? page : ItemStack.EMPTY);
		ItemStack copy = new ItemStack(Registration.ItemRegistry.WARP_BOOK.get());
		setContent(copy, pages);
		return copy;
	}

	public static int getRespawnsLeft(@NotNull ItemStack item)
	{
		CompoundTag tag = item.getTag();
		return tag == null ? 0 : tag.getInt(Database.TAG_WARP_BOOK_DEATHLY) + tag.getInt(Database.LEGACY_TAG_RESPAWNS);
	}
	
	public static void setRespawnsLeft(@NotNull ItemStack item, int deaths)
	{
		if (item.getItem() instanceof WarpBookItem)
		{
			CompoundTag tag = item.getOrCreateTag();
			tag.putInt(Database.TAG_WARP_BOOK_DEATHLY, deaths);
			tag.remove(Database.LEGACY_TAG_RESPAWNS);
		}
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

	@Override
	public @NotNull String getDescriptionId()
	{
		return WarpItem.getDescription(this);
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
