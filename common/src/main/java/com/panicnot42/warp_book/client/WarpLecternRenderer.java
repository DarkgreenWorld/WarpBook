/**
 * @author DarkgreenWorld, Claude Opus 5.5
 * Created at: 2026.10.10
 * Copyright (c) 2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.panicnot42.warp_book.Database;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// Same transforms as vanilla LecternRenderer, used for warp lecterns and vanilla lecterns
public class WarpLecternRenderer implements BlockEntityRenderer<BlockEntity, WarpLecternRenderer.RenderState>
{
    private static final SpriteId WARP_LECTERN_BOOK = new SpriteId(TextureAtlas.LOCATION_BLOCKS, Database.rl("block/warp_lectern_book"));
    private static final SpriteId WARP_BOOK_ON_LECTERN = new SpriteId(TextureAtlas.LOCATION_BLOCKS, Database.rl("block/warp_lectern_book"));

    private final SpriteGetter sprites;
    private final BookModel bookModel;
    private final BookModel.State bookState = BookModel.State.forAnimation(0.0F, 0.1F, 0.9F, 1.2F);

    public WarpLecternRenderer(BlockEntityRendererProvider.Context context)
    {
        sprites = context.sprites();
        bookModel = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }

    @Override
    public @NotNull RenderState createRenderState()
    {
        return new RenderState();
    }

    @Override
    public void extractRenderState(@NotNull BlockEntity blockEntity, @NotNull RenderState state, float partialTick, @NotNull Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress)
    {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, breakProgress);
        BlockState blockState = blockEntity.getBlockState();
        state.hasBook = true;
        state.book = WARP_LECTERN_BOOK;
        // A vanilla lectern draws nothing without a book and the vanilla book unless it holds a warp book
        if (blockEntity instanceof LecternBlockEntity)
        {
            state.hasBook = blockState.getValue(LecternBlock.HAS_BOOK);
            boolean warpBook = ClientHooks.isWarpBookOnLectern(blockEntity.getBlockPos(), state.hasBook);
            state.book = warpBook ? WARP_BOOK_ON_LECTERN : EnchantTableRenderer.BOOK_TEXTURE;
        }
        state.yRot = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise().toYRot();
    }

    @Override
    public void submit(@NotNull RenderState state, @NotNull PoseStack poseStack, @NotNull SubmitNodeCollector nodeCollector, @NotNull CameraRenderState cameraRenderState)
    {
        if (!state.hasBook)
            return;

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.0625F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.yRot);
        poseStack.rotateDegrees(Axis.ZP, 67.5F);
        poseStack.translate(0.0F, -0.125F, 0.0F);
        nodeCollector.submitModel(
                bookModel,
                bookState,
                poseStack,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                -1,
                state.book,
                sprites,
                0
        );
        if (state.breakProgress != null)
            nodeCollector.order(1).submitCrumblingOverlay(
                    bookModel,
                    bookState,
                    poseStack,
                    state.book.renderType(bookModel.renderType()),
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    -1,
                    state.breakProgress
            );
        poseStack.popPose();
    }

    public static class RenderState extends BlockEntityRenderState
    {
        public boolean hasBook;
        public float yRot;
        public SpriteId book = WARP_LECTERN_BOOK;
    }
}