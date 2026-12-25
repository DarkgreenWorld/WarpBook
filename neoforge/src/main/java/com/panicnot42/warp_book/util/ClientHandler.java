/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.util;

import com.panicnot42.warp_book.Database;
import com.panicnot42.warp_book.client.ClientHooks;
import com.panicnot42.warp_book.client.WarpLecternRenderer;
import com.panicnot42.warp_book.content.gui.GuiWarpScribingTable;
import com.panicnot42.warp_book.content.gui.GuiWarpBookItemInventory;
import com.panicnot42.warp_book.content.gui.inventory.MenuWarpBook;
import com.panicnot42.warp_book.content.gui.inventory.MenuWarpScribingTable;
import com.panicnot42.warp_book.registration.Registration;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = Database.MOD_ID, value = Dist.CLIENT)
public class ClientHandler
{
	// The tick event lives on the game bus, this class listens on the mod bus
	@SubscribeEvent
	public static void onClientSetup(@NotNull final FMLClientSetupEvent event)
	{
		event.enqueueWork(() -> NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, tick -> ClientHooks.tickWarpingVision()));
	}

	@SubscribeEvent
	public static void registerBlockColor(@NotNull final RegisterColorHandlersEvent.BlockTintSources event)
	{
		event.register(ClientHooks.warpPadTintSources(), Registration.BlockRegistry.WARP_PAD.get());
	}

	@SubscribeEvent
	public static void registerClientRegistries(@NotNull final RegisterEvent event)
	{
		event.register(ClientRegistries.MENU_SCREEN, helper ->
		{
			helper.register(BuiltInRegistries.MENU.getKey(Registration.MenuTypeRegistry.WARP_BOOK.get()), (MenuScreens.ScreenConstructor<MenuWarpBook, GuiWarpBookItemInventory>) GuiWarpBookItemInventory :: new);
			helper.register(BuiltInRegistries.MENU.getKey(Registration.MenuTypeRegistry.WARP_SCRIBING_TABLE.get()), (MenuScreens.ScreenConstructor<MenuWarpScribingTable, GuiWarpScribingTable>) GuiWarpScribingTable :: new);
		});
		event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper ->
		{
			helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Registration.BlockEntityRegistry.WARP_LECTERN.get()), (BlockEntityRendererProvider<BlockEntity, WarpLecternRenderer.RenderState>) WarpLecternRenderer :: new);
		});
	}
}
