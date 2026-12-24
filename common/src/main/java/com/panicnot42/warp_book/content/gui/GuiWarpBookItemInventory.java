/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.gui;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.content.gui.inventory.container.ContainerWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.MenuWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.SlotWarpBook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

public class GuiWarpBookItemInventory extends AbstractContainerScreen<MenuWarpBook>
{
	private static final Identifier iconLocation = Database.rl("textures/gui/warpinv.png");
	private static final Identifier deathBox = Database.rl("textures/gui/deathbox.png");
	private static final Identifier warpLecternBackground = Database.rl("textures/gui/warp_lectern_inv.png");
	
	private final ContainerWarpBook inventory;
	
	public GuiWarpBookItemInventory(MenuWarpBook warpBookContainerItem, Inventory player, Component title)
	{
		super(warpBookContainerItem, player, title);
		inventory = warpBookContainerItem.inventory;
		imageWidth = 194;
		imageHeight = 222;
	}

	@Override
	protected void renderLabels(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY)
	{
		Component s = menu.warpLectern ? title : inventory.getName();
		guiGraphics.drawString(font, s, (imageWidth - 18) / 2 - font.width(s) / 2, 6, 0xFF404040, false);
	}

	@Override
	protected void renderSlots(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY)
	{
		super.renderSlots(guiGraphics, mouseX, mouseY);
		for (Slot slot : menu.slots)
			if (slot instanceof SlotWarpBook pageSlot && pageSlot.isLocked())
				guiGraphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xB08B8B8B);
	}

	@Override
	public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
	{
		super.render(guiGraphics, mouseX, mouseY, partialTick);

		renderTooltip(guiGraphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(@NotNull GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY)
	{
		int k = (width - imageWidth) / 2;
		int l = (height - imageHeight) / 2;
		guiGraphics.blit(RenderPipelines.GUI_TEXTURED, menu.warpLectern ? warpLecternBackground : iconLocation, k, l, 0, 0, imageWidth, imageHeight, 256, 256);
		if (Database.deathPagesEnabled && !menu.warpLectern)
		{
			guiGraphics.blit(RenderPipelines.GUI_TEXTURED, deathBox, k, l, 0, 0, imageWidth, imageHeight, 256, 256);
		}
	}
}
