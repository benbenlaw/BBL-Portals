package com.benbenlaw.portals.portal;

import com.benbenlaw.portals.portal.frame.PortalFrameTester;
import com.benbenlaw.portals.util.CustomPortalApiRegistry;
import com.benbenlaw.portals.util.CustomPortalHelper;
import com.benbenlaw.portals.util.PortalIgnitionSource;
import com.benbenlaw.portals.util.PortalLink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;

import java.util.Optional;

public class PortalPlacer {

    private PortalPlacer() {}

    public static boolean attemptPortalLight(Level world, BlockPos portalPos, PortalIgnitionSource ignitionSource) {
        return attemptPortalLight(
            world,
            portalPos,
            CustomPortalHelper.getClosestFrameBlock(world, portalPos),
            ignitionSource
        );
    }

    public static boolean attemptPortalLight(Level world, BlockPos portalPos, BlockPos framePos, PortalIgnitionSource ignitionSource) {
        Block foundationBlock = world.getBlockState(framePos).getBlock();
        PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(foundationBlock);

        if (
            link == null || !link.doesIgnitionMatch(ignitionSource) || !link.canLightInDim(
                world.dimension().identifier()
            )
        )
            return false;
        return createPortal(link, world, portalPos, foundationBlock, framePos, ignitionSource);
    }

    private static boolean createPortal(
        PortalLink link,
        Level world,
        BlockPos pos,
        Block foundationBlock,
        BlockPos framePos,
        PortalIgnitionSource ignitionSource
    ) {



        PortalFrameTester tester =
                link.getFrameTester()
                        .createInstanceOfPortalFrameTester()
                        .withPortalLink(link);

        Optional<PortalFrameTester> optional =
                tester.getNewPortal(world, pos, Direction.Axis.X, foundationBlock);

        // try Z axis if X axis fails
        if (optional.isEmpty()) {
            optional = tester.getNewPortal(world, pos, Direction.Axis.Z, foundationBlock);
        }
        // is valid frame, and is correct size(if applicable)
        if (optional.isPresent()) {
            if (
                optional.get().isRequestedSize(link.forcedWidth, link.forcedHeight)
                    && link.getPortalPreIgniteEvent().attemptLight(ignitionSource.player, world, pos, framePos, ignitionSource)
            ) {
                optional.get().lightPortal(foundationBlock);
                link.getPortalIgniteEvent().afterLight(ignitionSource.player, world, pos, framePos, ignitionSource);
            }
            return true;
        }
        return false;
    }

    public static Optional<BlockUtil.FoundRectangle> createDestinationPortal(ServerLevel world, BlockPos blockPos, BlockState frameBlock, Direction.Axis axis) {
        return createDestinationPortal(world, blockPos, frameBlock, axis, 0, 0);
    }

    public static Optional<BlockUtil.FoundRectangle> createDestinationPortal(
        ServerLevel world,
        BlockPos blockPos,
        BlockState frameBlock,
        Direction.Axis axis,
        int size1,
        int size2
    ) {
        boolean sized = size1 > 0 && size2 > 0;

        WorldBorder worldBorder = world.getWorldBorder();
        PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(frameBlock.getBlock());
        PortalFrameTester portalFrameTester = link.getFrameTester().createInstanceOfPortalFrameTester();

        int topY = Math.min(world.getMaxY(), world.getMinY() + world.getLogicalHeight()) - 5;
        int bottomY = world.getMinY() + 5;

        if (world.dimension().identifier().equals(link.dimID)) {
            if (link.portalSearchYTop != null)
                topY = link.portalSearchYTop;
            if (link.portalSearchYBottom != null)
                bottomY = link.portalSearchYBottom;
        } else {
            if (link.returnPortalSearchYTop != null)
                topY = link.returnPortalSearchYTop;
            if (link.returnPortalSearchYBottom != null)
                bottomY = link.returnPortalSearchYBottom;
        }

        for (BlockPos.MutableBlockPos mutable : BlockPos.spiralAround(blockPos, 32, Direction.WEST, Direction.SOUTH)) {
            BlockPos testingPos = mutable.immutable();
            if (!worldBorder.isWithinBounds(testingPos))
                continue;

            for (int y = topY; y >= bottomY; y--) {
                if (canHoldPortal(world.getBlockState(testingPos.atY(y)))) {
                    BlockPos testRect = sized
                        ? portalFrameTester.doesPortalFitAt(world, testingPos.atY(y + 1), axis, size1, size2)
                        : portalFrameTester.doesPortalFitAt(world, testingPos.atY(y + 1), axis);
                    if (testRect != null) {
                        if (sized)
                            portalFrameTester.createPortal(world, testRect, frameBlock, axis, size1, size2);
                        else
                            portalFrameTester.createPortal(world, testRect, frameBlock, axis);
                        return Optional.of(portalFrameTester.getRectangle());
                    }
                }
            }
        }
        if (sized)
            portalFrameTester.createPortal(world, blockPos, frameBlock, axis, size1, size2);
        else
            portalFrameTester.createPortal(world, blockPos, frameBlock, axis);
        return Optional.of(portalFrameTester.getRectangle());
    }

    private static boolean canHoldPortal(BlockState state) {
        return state.isSolid();
    }
}