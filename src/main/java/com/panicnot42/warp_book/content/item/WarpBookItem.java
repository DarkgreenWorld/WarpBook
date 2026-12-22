/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.item;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.core.IDeclareWarp;
import com.panicnot42.warp_book.content.core.WarpColors;
import com.panicnot42.warp_book.content.gui.GuiBook;
import com.panicnot42.warp_book.content.gui.inventory.MenuWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.container.ContainerWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.container.ContainerWarpBookSpecial;
import com.panicnot42.warp_book.registration.Registration;
import com.panicnot42.warp_book.util.WarpUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.NotNull;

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
				NetworkHooks.openScreen(serverPlayer, new MenuProvider()
				{
				    @Override
				    public Component getDisplayName()
				    {
				        return Component.empty();
				    }

				    @Override
				    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player)
				    {
				        return new MenuWarpBook(id, inv,
				                new ContainerWarpBook(itemStack),
				                new ContainerWarpBookSpecial(itemStack));
				    }
				}, buf ->
				{
				    buf.writeItem(itemStack);
				    buf.writeBoolean(false);
				});

		}
		else
		{
			if (level.isClientSide())
				openGui(player, usedHand);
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
	
	@OnlyIn(Dist.CLIENT)
	public static void openGui(Player player, InteractionHand usedHand)
	{
		Minecraft.getInstance().setScreen(new GuiBook(player, usedHand));
	}

	@Override
	public void appendHoverText(
			@NotNull ItemStack stack,
			@NotNull Level level,
			@NotNull List<Component> tooltipComponents,
			@NotNull TooltipFlag tooltipFlag)
	{
	    int amount = (int) WarpBookItem.getContent(stack).stream().filter(itemStack -> !itemStack.isEmpty()).count();

		tooltipComponents.add(Component.translatable(Database.GUI_TEXT_WARP_BOOK_TOOLTIP, amount));
	}

	@Override
	public boolean isRepairable(ItemStack stack)
	{
		return false;
	}

	public static NonNullList<ItemStack> getContent(ItemStack stack)
	{
		NonNullList<ItemStack> list = NonNullList.create();
		list.addAll(Collections.nCopies(54, ItemStack.EMPTY));
		CompoundTag rootTag = stack.getTag();
		if (rootTag == null)
			return list;

		List<ItemStack> displaced = new ArrayList<>();
		for (ListTag pages : List.of(
				rootTag.getCompound(Database.TAG_INVENTORY).getList("Items", Tag.TAG_COMPOUND),
				rootTag.getCompound(Database.LEGACY_TAG_WARP_BOOK_CONTENT).getList("Items", Tag.TAG_COMPOUND),
				rootTag.getList(Database.LEGACY_TAG_WARP_BOOK_CONTENT, Tag.TAG_COMPOUND)))
		{
			for (int i = 0; i < pages.size(); i++)
			{
				CompoundTag pageTag = pages.getCompound(i);
				ItemStack page = WarpUtils.upgradePage(ItemStack.of(pageTag));
				int slot = pageTag.contains("Slot") ? pageTag.getInt("Slot") : i;
				if (page.isEmpty())
					continue;
				if (slot >= 0 && slot < list.size() && list.get(slot).isEmpty())
					list.set(slot, page);
				else
					displaced.add(page);
			}
		}

		for (ItemStack page : displaced)
		{
			int slot = list.indexOf(ItemStack.EMPTY);
			if (slot >= 0)
				list.set(slot, page);
			else
				list.add(page);
		}
		return list;
	}

	public static void setWarpBookContent(ItemStack stack, NonNullList<ItemStack> list)
	{
		NonNullList<ItemStack> pages = list.stream().map(WarpUtils::upgradePage).collect(Collectors.toCollection(NonNullList::create));
		CompoundTag rootTag = stack.getOrCreateTag();
		rootTag.put(Database.TAG_INVENTORY, ContainerHelper.saveAllItems(new CompoundTag(), pages));
		rootTag.remove(Database.LEGACY_TAG_WARP_BOOK_CONTENT);
		if (rootTag.contains(Database.LEGACY_TAG_RESPAWNS))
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
		setWarpBookContent(copy, pages);
		return copy;
	}

	public static int getRespawnsLeft(@NotNull ItemStack item)
	{
		CompoundTag tag = item.getTag();
	    return tag != null ? tag.getInt(Database.TAG_WARP_BOOK_DEATHLY) + tag.getInt(Database.LEGACY_TAG_RESPAWNS) : 0;
	}
	
	public static void setRespawnsLeft(@NotNull ItemStack item, int deaths)
	{
		CompoundTag tag = item.getOrCreateTag();
		tag.putInt(Database.TAG_WARP_BOOK_DEATHLY, deaths);
		tag.remove(Database.LEGACY_TAG_RESPAWNS);
	}
	
	public static void decrRespawnsLeft(ItemStack item)
	{
		setRespawnsLeft(item, getRespawnsLeft(item) - 1);
	}
	
	@Override
	@OnlyIn(Dist.CLIENT)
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
