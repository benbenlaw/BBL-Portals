package com.benbenlaw.portals.client.render;

import com.benbenlaw.portals.block.CustomPortalBlock;
import com.benbenlaw.portals.portal.frame.CirclePortalAreaHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders a portal preview into a GUI. Same approach as the structure preview renderer in BBL Rooms: the blocks are
 * tesselated into a picture-in-picture texture which the GUI then blits.
 * <p>
 * A renderer owns a single texture, so use one renderer instance per preview that is visible at the same time.
 */
public class PortalPreviewRenderer extends PictureInPictureRenderer<PortalPreviewRenderState> {

    private static final int FULL_BRIGHT = 15728880;

    private final ModelBlockRenderer blockRenderer;
    private final String textureLabel;

    private PortalPreviewRenderState lastState = null;

    public PortalPreviewRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
        this.textureLabel = "portals_preview_" + System.identityHashCode(this);
        this.blockRenderer = new ModelBlockRenderer(
                Minecraft.getInstance().options.ambientOcclusion().get(),
                false,
                Minecraft.getInstance().getBlockColors()
        );
    }

    @Override
    public Class<PortalPreviewRenderState> getRenderStateClass() {
        return PortalPreviewRenderState.class;
    }

    @Override
    protected boolean textureIsReadyToBlit(PortalPreviewRenderState state) {
        return state.equals(lastState);
    }

    @Override
    protected void renderToTexture(PortalPreviewRenderState state, PoseStack poseStack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;

        int width = state.width();
        int height = state.height();
        boolean flat = state.flat();

        BlockState portal = state.portal().setValue(CustomPortalBlock.AXIS, flat ? Direction.Axis.Y : Direction.Axis.X);

        // frame ring around the outside, portal blocks inside
        Map<BlockPos, BlockState> structure = new HashMap<>(width * height * 2);
        for (int a = 0; a < width; a++) {
            for (int b = 0; b < height; b++) {
                boolean isFrame = a == 0 || a == width - 1 || b == 0 || b == height - 1;
                if (state.circle()) {
                    // the circle sits inside the frame, so shift by one to get its own coordinates
                    isFrame = CirclePortalAreaHelper.isFrame(a - 1, b - 1, width - 2);
                    if (!isFrame && !CirclePortalAreaHelper.isInside(a - 1, b - 1, width - 2))
                        continue;
                }
                BlockPos pos = flat ? new BlockPos(a, 0, b) : new BlockPos(a, b, 0);
                structure.put(pos, isFrame ? state.frame() : portal);
            }
        }

        float sizeX = width;
        float sizeY = flat ? 1 : height;
        float sizeZ = flat ? height : 1;
        float scale = state.inViewScale() / Math.max(1.0f, Math.max(width, height));

        PortalPreviewLevel level = new PortalPreviewLevel(mc.level, structure, state.tint());

        poseStack.pushPose();
        poseStack.translate(0, 0, 100.0f);
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.XP.rotationDegrees(210f));
        poseStack.mulPose(Axis.YP.rotationDegrees(state.rotation()));
        poseStack.translate(-sizeX / 2.0f, -sizeY / 2.0f, -sizeZ / 2.0f);

        // solid frame first, translucent portal blocks after
        for (var entry : structure.entrySet()) {
            if (entry.getValue() != portal)
                renderBlock(level, entry.getValue(), entry.getKey(), poseStack);
        }
        this.bufferSource.endBatch();
        for (var entry : structure.entrySet()) {
            if (entry.getValue() == portal)
                renderBlock(level, entry.getValue(), entry.getKey(), poseStack);
        }

        poseStack.popPose();
        this.bufferSource.endBatch();
        this.lastState = state;
    }

    private void renderBlock(PortalPreviewLevel level, BlockState state, BlockPos pos, PoseStack poseStack) {
        poseStack.pushPose();
        poseStack.translate(pos.getX(), pos.getY(), pos.getZ());

        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);

        var renderType = model.hasMaterialFlag(BakedQuad.FLAG_TRANSLUCENT)
                ? Sheets.translucentBlockSheet()
                : Sheets.cutoutBlockSheet();
        VertexConsumer buffer = this.bufferSource.getBuffer(renderType);

        BlockQuadOutput output = (_, _, _, quad, instance) -> {
            instance.setLightCoords(FULL_BRIGHT);
            buffer.putBakedQuad(poseStack.last(), quad, instance);
        };

        this.blockRenderer.tesselateBlock(output, 0, 0, 0, level, pos, state, model, 0);

        poseStack.popPose();
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return this.textureLabel;
    }
}
