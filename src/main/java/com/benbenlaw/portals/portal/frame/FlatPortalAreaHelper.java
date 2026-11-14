package com.benbenlaw.portals.portal.frame;

import com.benbenlaw.portals.block.CustomPortalBlock;
import com.benbenlaw.portals.block.PortalTextures;
import com.benbenlaw.portals.block.PortalsBlocks;
import com.benbenlaw.portals.event.PortalSoundEvent;
import com.benbenlaw.portals.util.CustomPortalApiRegistry;
import com.benbenlaw.portals.util.CustomPortalHelper;
import com.benbenlaw.portals.util.PortalLink;
import com.google.common.collect.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.function.Predicate;

public class FlatPortalAreaHelper extends PortalFrameTester {

    protected final int maxXSize = 21, maxZSize = 21;

    protected int xSize = -1, zSize = -1;

    public FlatPortalAreaHelper() {}


    public FlatPortalAreaHelper init(LevelAccessor world, BlockPos blockPos, Direction.Axis axis, Block... foundations) {
        VALID_FRAME = Sets.newHashSet(foundations);
        this.world = world;
        this.lowerCorner = this.getLowerCorner(blockPos, Direction.Axis.X, Direction.Axis.Z);
        this.foundPortalBlocks = 0;
        if (lowerCorner == null) {
            lowerCorner = blockPos;
            xSize = zSize = 1;
        } else {
            this.xSize = this.getSize(Direction.Axis.X, 2, maxXSize);
            if (this.xSize > 0) {
                this.zSize = this.getSize(Direction.Axis.Z, 2, maxZSize);
                if (checkForValidFrame(Direction.Axis.X, Direction.Axis.Z, xSize, zSize)) {
                    countExistingPortalBlocks(Direction.Axis.X, Direction.Axis.Z, xSize, zSize);
                } else {
                    lowerCorner = null;
                    xSize = zSize = 1;
                }
            }
        }
        return this;
    }


    public Optional<PortalFrameTester> getNewPortal(
        LevelAccessor worldAccess,
        BlockPos blockPos,
        Direction.Axis axis,
        Block... foundations
    ) {
        return getOrEmpty(
            worldAccess,
            blockPos,
            areaHelper -> areaHelper.isValidFrame() && areaHelper.foundPortalBlocks == 0,
            axis,
            foundations
        );
    }

    public Optional<PortalFrameTester> getOrEmpty(
        LevelAccessor worldAccess,
        BlockPos blockPos,
        Predicate<PortalFrameTester> predicate,
        Direction.Axis axis,
        Block... foundations
    ) {
        return Optional.of(
            (PortalFrameTester) new FlatPortalAreaHelper().init(worldAccess, blockPos, axis, foundations)
        )
            .filter(
                predicate
            );
    }

    public boolean isAlreadyLitPortalFrame() {
        return this.isValidFrame() && this.foundPortalBlocks == this.xSize * this.zSize;
    }

    public boolean isValidFrame() {
        return this.lowerCorner != null && xSize >= 2 && zSize >= 2 && xSize < maxXSize && zSize < maxZSize;
    }

    public void lightPortal(Block frameBlock) {
        PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(frameBlock);

        BlockState blockState =
                (link != null
                        ? link.getPortalBlock().defaultBlockState()
                        : PortalsBlocks.CUSTOM_PORTAL.get().defaultBlockState())
                        .setValue(CustomPortalBlock.AXIS, Direction.Axis.Y)
                        .setValue(
                                CustomPortalBlock.PORTAL_TEXTURES,
                                link != null
                                        ? link.portalTexture
                                        : PortalTextures.DEFAULT
                        );

        BlockPos.betweenClosed(
                this.lowerCorner,
                this.lowerCorner
                        .relative(Direction.Axis.X, this.xSize - 1)
                        .relative(Direction.Axis.Z, this.zSize - 1)
        ).forEach(pos -> this.world.setBlock(pos, blockState, 18));
    }


    @Override
    public void createPortal(Level world, BlockPos pos, BlockState frameBlock, Direction.Axis axis) {
        for (int i = -1; i < 3; i++) {
            world.setBlockAndUpdate(pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, -1), frameBlock);
            world.setBlockAndUpdate(pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, 2), frameBlock);

            world.setBlockAndUpdate(pos.relative(Direction.Axis.Z, i).relative(Direction.Axis.X, -1), frameBlock);
            world.setBlockAndUpdate(pos.relative(Direction.Axis.Z, i).relative(Direction.Axis.X, 2), frameBlock);
        }
        for (int i = 0; i < 2; i++) {
            placeLandingPad(world, pos.relative(Direction.Axis.X, i).below(), frameBlock);
            placeLandingPad(world, pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, 1).below(), frameBlock);

            fillAirAroundPortal(world, pos.relative(Direction.Axis.X, i).above());
            fillAirAroundPortal(world, pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, 1).above());
            fillAirAroundPortal(world, pos.relative(Direction.Axis.X, i).above(2));
            fillAirAroundPortal(world, pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, 1).above(2));
        }
        // inits this instance based off of the newly created portal;
        this.lowerCorner = pos;
        this.xSize = zSize = 2;
        this.world = world;
        this.foundPortalBlocks = 4;
        lightPortal(frameBlock.getBlock());
    }

    @Override
    public void createPortal(Level world, BlockPos pos, BlockState frameBlock, Direction.Axis axis, int xSize, int zSize) {
        // isValidFrame only accepts sizes below the max
        xSize = Mth.clamp(xSize, 2, maxXSize - 1);
        zSize = Mth.clamp(zSize, 2, maxZSize - 1);

        for (int i = -1; i <= xSize; i++) {
            world.setBlockAndUpdate(pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, -1), frameBlock);
            world.setBlockAndUpdate(pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, zSize), frameBlock);
        }
        for (int i = -1; i <= zSize; i++) {
            world.setBlockAndUpdate(pos.relative(Direction.Axis.Z, i).relative(Direction.Axis.X, -1), frameBlock);
            world.setBlockAndUpdate(pos.relative(Direction.Axis.Z, i).relative(Direction.Axis.X, xSize), frameBlock);
        }
        for (int i = 0; i < xSize; i++) {
            for (int j = 0; j < zSize; j++) {
                BlockPos inner = pos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, j);
                placeLandingPad(world, inner.below(), frameBlock);
                fillAirAroundPortal(world, inner.above());
                fillAirAroundPortal(world, inner.above(2));
            }
        }
        // inits this instance based off of the newly created portal;
        this.lowerCorner = pos;
        this.xSize = xSize;
        this.zSize = zSize;
        this.world = world;
        this.foundPortalBlocks = xSize * zSize;
        lightPortal(frameBlock.getBlock());
    }

    @Override
    public BlockPos doesPortalFitAt(Level world, BlockPos attemptPos, Direction.Axis axis, int xSize, int zSize) {
        // whole footprint (portal + frame) must be free, with headroom above it
        for (int i = -1; i <= xSize; i++) {
            for (int j = -1; j <= zSize; j++) {
                BlockPos check = attemptPos.relative(Direction.Axis.X, i).relative(Direction.Axis.Z, j);
                for (int k = 0; k < 3; k++) {
                    BlockState state = world.getBlockState(check.above(k));
                    if (!state.canBeReplaced() || state.liquid())
                        return null;
                }
            }
        }
        return attemptPos;
    }

    protected void fillAirAroundPortal(Level world, BlockPos pos) {
        if (world.getBlockState(pos).isSolid())
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
    }

    protected void placeLandingPad(Level world, BlockPos pos, BlockState frameBlock) {
        if (!world.getBlockState(pos).isSolid())
            world.setBlockAndUpdate(pos, frameBlock);
    }

    @Override
    public boolean isRequestedSize(int attemptWidth, int attemptHeight) {
        return ((xSize == attemptWidth || attemptHeight == 0) && (zSize == attemptHeight) || attemptWidth == 0) || ((xSize == attemptHeight
            || attemptHeight == 0) && (zSize == attemptWidth || attemptWidth == 0));
    }

    @Override
    public BlockUtil.FoundRectangle getRectangle() {
        return new BlockUtil.FoundRectangle(lowerCorner, xSize, zSize);
    }

    @Override
    public Direction.Axis getAxis1() {
        return Direction.Axis.X;
    }

    @Override
    public Direction.Axis getAxis2() {
        return Direction.Axis.Z;
    }

    @Override
    public BlockPos doesPortalFitAt(Level world, BlockPos attemptPos, Direction.Axis axis) {
        BlockUtil.FoundRectangle rect = BlockUtil.getLargestRectangleAround(
            attemptPos.above(),
            Direction.Axis.X,
            4,
            Direction.Axis.Z,
            4,
            blockPos -> world.getBlockState(blockPos).isSolid() && !world.getBlockState(
                blockPos.above()
            ).isSolid() && !world.getBlockState(
                blockPos.above()
            ).liquid() && !world.getBlockState(
                blockPos.above(2)
            ).isSolid() && !world.getBlockState(blockPos.above(2)).liquid()
        );
        return rect.axis1Size >= 4 && rect.axis2Size >= 4 ? rect.minCorner : null;
    }

    @Override
    public Vec3 getEntityOffsetInPortal(BlockUtil.FoundRectangle arg, Entity entity, Direction.Axis portalAxis) {
        EntityDimensions entityDimensions = entity.getDimensions(entity.getPose());
        double xSize = arg.axis1Size - entityDimensions.width();
        double zSize = arg.axis2Size - entityDimensions.width();

        double deltaX = Mth.inverseLerp(entity.getX(), arg.minCorner.getX(), arg.minCorner.getX() + xSize);
        double deltaY = Mth.inverseLerp(entity.getY(), arg.minCorner.getY() - 1D, arg.minCorner.getY() + 1D);
        double deltaZ = Mth.inverseLerp(entity.getZ(), arg.minCorner.getZ(), arg.minCorner.getZ() + zSize);

        return new Vec3(deltaX, deltaY, deltaZ);
    }

    @Override
    public TeleportTransition getTPTargetInPortal(
        ServerLevel world,
        BlockUtil.FoundRectangle portalRect,
        Direction.Axis portalAxis,
        Vec3 prevOffset,
        Entity entity,
        PortalLink link
    ) {
        var entityDimensions = entity.getDimensions(entity.getPose());
        var xSize = portalRect.axis1Size - entityDimensions.width();
        var zSize = portalRect.axis2Size - entityDimensions.width();

        var x = Mth.lerp(prevOffset.x, portalRect.minCorner.getX(), portalRect.minCorner.getX() + xSize);
        var z = Mth.lerp(prevOffset.z, portalRect.minCorner.getZ(), portalRect.minCorner.getZ() + zSize);

        TeleportTransition.PostTeleportTransition post = TeleportTransition.PLAY_PORTAL_SOUND.then(entityx -> {
            entityx.placePortalTicket(portalRect.minCorner);
            link.executePostTPEvent(entityx);
            if (entityx instanceof Player player) {
                PortalSoundEvent sound = link.getPostTpPortalAmbienceEvent().execute(player);
                if (sound != null) {
                    entityx.playSound(sound.sound(), sound.volume(), sound.pitch());
                }
            }
        });
        return new TeleportTransition(
            world,
            new Vec3(x, portalRect.minCorner.getY() + 1D, z),
            entity.getDeltaMovement(),
            entity.getYRot(),
            entity.getXRot(),
            post
        );
    }
}