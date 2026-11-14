package com.benbenlaw.portals.client.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A spinning portal (frame + lit portal blocks) drawn into a GUI rectangle.
 *
 * @param width       outer size (including the frame) along the portal's first axis
 * @param height      outer size (including the frame) along the portal's second axis
 * @param flat        true for end-portal style portals lying on the ground
 * @param circle      true for upright circle portals, width is then the diameter plus the frame
 * @param tint        RGB tint of the portal blocks
 * @param rotation    spin around the vertical axis, in degrees
 * @param inViewScale size in GUI pixels that the portal's largest side is scaled to
 */
public record PortalPreviewRenderState(
        BlockState frame,
        BlockState portal,
        int width,
        int height,
        boolean flat,
        boolean circle,
        int tint,
        float rotation,
        float inViewScale,
        int x0,
        int y0,
        int x1,
        int y1,
        float scale,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {

    public PortalPreviewRenderState(
            BlockState frame, BlockState portal, int width, int height, boolean flat, boolean circle, int tint,
            float rotation, float inViewScale, int x0, int y0, int x1, int y1
    ) {
        this(
                frame, portal, width, height, flat, circle, tint, rotation, inViewScale,
                x0, y0, x1, y1, 1.0f, null,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null)
        );
    }
}
