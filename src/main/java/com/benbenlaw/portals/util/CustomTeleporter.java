package com.benbenlaw.portals.util;

import com.benbenlaw.portals.Portals;
import com.benbenlaw.portals.portal.PortalPlacer;
import com.benbenlaw.portals.portal.frame.PortalFrameTester;
import net.minecraft.util.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public class CustomTeleporter {

    private CustomTeleporter() {}

    public static TeleportTransition createTeleportTarget(Level world, Entity entity, Block portalBase, BlockPos portalPos) {
        PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(portalBase);
        if (link == null)
            return null;
        if (!link.meetsTravelRequirements(entity)) {
            if (entity instanceof Player player)
                player.sendOverlayMessage(link.getTravelRequirementMessage());
            return null;
        }
        if (link.getBeforeTPEvent().execute(entity) == ShouldTeleport.CANCEL_TP)
            return null;
        ResourceKey<Level> destKey = world.dimension() == Portals.DIMENSIONS.get(
            link.dimID
        ) ? Portals.DIMENSIONS.get(link.returnDimID) : Portals.DIMENSIONS.get(link.dimID);
        ServerLevel destination = ((ServerLevel) world).getServer().getLevel(destKey);
        if (destination == null)
            return null;
        if (!entity.canUsePortal(false))
            return null;

        return customTPTarget(destination, entity, portalPos, portalBase, link.getFrameTester());
    }

    private static TeleportTransition customTPTarget(
        ServerLevel destinationWorld,
        Entity entity,
        BlockPos enteredPortalPos,
        Block frameBlock,
        PortalFrameTester.PortalFrameTesterFactory portalFrameTesterFactory
    ) {
        Direction.Axis portalAxis = CustomPortalHelper.getAxisFrom(entity.level().getBlockState(enteredPortalPos));
        BlockUtil.FoundRectangle fromPortalRectangle = portalFrameTesterFactory.createInstanceOfPortalFrameTester()
            .init(entity.level(), enteredPortalPos, portalAxis, frameBlock)
            .getRectangle();

        GlobalPos destinationPos = Portals.PORTAL_LINKING_STORAGE.getDestination(
                fromPortalRectangle.minCorner,
                entity.level().dimension()
        );

        if (destinationPos != null && destinationPos.dimension().equals(destinationWorld.dimension())) {
            PortalFrameTester portalFrameTester = portalFrameTesterFactory.createInstanceOfPortalFrameTester()
                    .init(destinationWorld, destinationPos.pos(), portalAxis, frameBlock);

            if (portalFrameTester.isValidFrame()) {
                if (!portalFrameTester.isAlreadyLitPortalFrame()) {
                    portalFrameTester.lightPortal(frameBlock);
                }

                PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(frameBlock);
                return portalFrameTester.getTPTargetInPortal(
                        destinationWorld,
                        portalFrameTester.getRectangle(),
                        portalAxis,
                        portalFrameTester.getEntityOffsetInPortal(fromPortalRectangle, entity, portalAxis),
                        entity,
                        link
                );
            }
        }
        return createDestinationPortal(destinationWorld, entity, portalAxis, fromPortalRectangle, frameBlock.defaultBlockState());
    }

    public static TeleportTransition createDestinationPortal(
        ServerLevel destination,
        Entity entity,
        Direction.Axis axis,
        BlockUtil.FoundRectangle portalFramePos,
        BlockState frameBlock
    ) {
        WorldBorder worldBorder = destination.getWorldBorder();
        double xMin = Math.max(-2.9999872E7D, worldBorder.getMinX() + 16.0D);
        double zMin = Math.max(-2.9999872E7D, worldBorder.getMinZ() + 16.0D);
        double xMax = Math.min(2.9999872E7D, worldBorder.getMaxX() - 16.0D);
        double zMax = Math.min(2.9999872E7D, worldBorder.getMaxZ() - 16.0D);
        double scaleFactor = DimensionType.getTeleportationScale(entity.level().dimensionType(), destination.dimensionType());
        BlockPos blockPos3 = BlockPos.containing(
            Mth.clamp(entity.getX() * scaleFactor, xMin, xMax),
            entity.getY(),
            Mth.clamp(entity.getZ() * scaleFactor, zMin, zMax)
        );
        PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(frameBlock.getBlock());
        // 0 = default size; otherwise copy the inner size of the portal that was entered
        int size1 = link.retainPortalSize ? portalFramePos.axis1Size : 0;
        int size2 = link.retainPortalSize ? portalFramePos.axis2Size : 0;
        Optional<BlockUtil.FoundRectangle> portal = PortalPlacer.createDestinationPortal(destination, blockPos3, frameBlock, axis, size1, size2);
        if (portal.isPresent()) {
            PortalFrameTester portalFrameTester = link.getFrameTester().createInstanceOfPortalFrameTester();

            Portals.PORTAL_LINKING_STORAGE.createLink(
                portalFramePos.minCorner,
                entity.level().dimension(),
                portal.get().minCorner,
                destination.dimension()
            );
            return portalFrameTester.getTPTargetInPortal(
                destination,
                portal.get(),
                axis,
                portalFrameTester.getEntityOffsetInPortal(portalFramePos, entity, axis),
                entity,
                link
            );
        }

        return idkWhereToPutYou(destination, entity, blockPos3);
    }

    protected static TeleportTransition idkWhereToPutYou(ServerLevel world, Entity entity, BlockPos pos) {
        System.out.println("Unable to find tp location, forced to place on top of world");
        BlockPos destinationPos = world.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos);
        return new TeleportTransition(
            world,
            new Vec3(destinationPos.getX() + .5, destinationPos.getY(), destinationPos.getZ() + .5),
            entity.getDeltaMovement(),
            entity.getYRot(),
            entity.getXRot(),
            TeleportTransition.DO_NOTHING
        );
    }
}