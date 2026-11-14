package com.benbenlaw.portals.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Fake level holding only the blocks of a portal preview, so the block renderer culls faces between them and the
 * portal tint source can read the preview's tint instead of looking the portal up in the real world.
 */
public record PortalPreviewLevel(ClientLevel realLevel, Map<BlockPos, BlockState> structure, int tint) implements BlockAndTintGetter {

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockState state = structure.get(pos);
        return state != null ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return LightEngine.MAX_LEVEL;
    }

    @Override
    public int getRawBrightness(BlockPos pos, int ambientDarkening) {
        return LightEngine.MAX_LEVEL - ambientDarkening;
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return realLevel.getLightEngine();
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return realLevel.cardinalLighting();
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        return realLevel.getBlockTint(pos, resolver);
    }

    @Override
    public int getHeight() {
        return realLevel.getHeight();
    }

    @Override
    public int getMinY() {
        return realLevel.getMinY();
    }
}
