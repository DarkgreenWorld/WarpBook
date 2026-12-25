/**
 * @author DarkgreenWorld, Gemini Neon
 * Created at: 2026.12.25
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */package com.panicnot42.warp_book.mixin;

import com.panicnot42.warp_book.client.WarpLecternRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(BlockEntityRenderers.class)
public abstract class MixinBlockEntityRenderers
{
	@Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
	private static void warp_book$replaceLecternRenderer(
			BlockEntityRendererProvider.Context context,
			CallbackInfoReturnable<Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>>> cir)
	{
		Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>> renderers = new HashMap<>(cir.getReturnValue());
		renderers.put(BlockEntityTypes.LECTERN, new WarpLecternRenderer(context));
		cir.setReturnValue(Map.copyOf(renderers));
	}
}
