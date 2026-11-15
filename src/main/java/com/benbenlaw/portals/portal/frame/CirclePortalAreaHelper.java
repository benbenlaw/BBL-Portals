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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Upright circular portal. The inside of the portal is a circle of the given diameter and the frame is every block
 * touching the side of an inside block (diagonal "corner" blocks are not needed).
 * <p>
 * {@link #lowerCorner} is the lowest corner of the square the circle sits in, which is not itself inside the portal.
 * {@link #getRectangle()} is anchored on the first block of the bottom row instead so the portal can be found again
 * from that position.
 */
public class CirclePortalAreaHelper extends PortalFrameTester {

    public static final int MIN_DIAMETER = 4;
    public static final int MAX_DIAMETER = 21;
    public static final int DEFAULT_DIAMETER = 4;

    private static final int[][] NEIGHBOURS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

    protected Direction.Axis axis;

    protected int diameter;

    public CirclePortalAreaHelper() {}

    /**
     * Whether cell (i, j) of a diameter x diameter square is inside the circle. Cells outside the square are never
     * inside.
     */
    public static boolean isInside(int i, int j, int diameter) {
        double radius = diameter / 2.0;
        double dx = i + 0.5 - radius;
        double dy = j + 0.5 - radius;
        return dx * dx + dy * dy <= radius * radius;
    }

    /** Whether cell (i, j) is a frame block, i.e. not inside the circle but touching the side of a cell that is */
    public static boolean isFrame(int i, int j, int diameter) {
        if (isInside(i, j, diameter))
            return false;
        for (int[] n : NEIGHBOURS) {
            if (isInside(i + n[0], j + n[1], diameter))
                return true;
        }
        return false;
    }

    public static int insideCount(int diameter) {
        int count = 0;
        for (int i = 0; i < diameter; i++)
            for (int j = 0; j < diameter; j++)
                if (isInside(i, j, diameter))
                    count++;
        return count;
    }

    /** Offset of the first inside cell on the bottom row */
    public static int bottomRowStart(int diameter) {
        for (int i = 0; i < diameter; i++)
            if (isInside(i, 0, diameter))
                return i;
        return 0;
    }

    private static int clampDiameter(int diameter) {
        return Mth.clamp(diameter <= 0 ? DEFAULT_DIAMETER : diameter, MIN_DIAMETER, MAX_DIAMETER);
    }

    private BlockPos cell(BlockPos corner, int i, int j) {
        return corner.relative(axis, i).above(j);
    }

    @Override
    public PortalFrameTester init(LevelAccessor world, BlockPos blockPos, Direction.Axis axis, Block... foundations) {
        VALID_FRAME = Sets.newHashSet(foundations);
        this.world = world;
        this.axis = axis;
        this.foundPortalBlocks = 0;
        this.diameter = 0;
        this.lowerCorner = blockPos;

        if (!validStateInsidePortal(world.getBlockState(blockPos), VALID_FRAME))
            return this;

        // flood fill the open space in the portal's plane, offsets are relative to blockPos
        Set<Long> found = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        int maxCells = insideCount(MAX_DIAMETER);
        queue.add(new int[] { 0, 0 });
        found.add(key(0, 0));
        int minA = 0, maxA = 0, minY = 0, maxY = 0;

        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            for (int[] n : NEIGHBOURS) {
                int a = current[0] + n[0];
                int y = current[1] + n[1];
                if (found.contains(key(a, y)))
                    continue;
                BlockPos pos = cell(blockPos, a, y);
                if (!validStateInsidePortal(world.getBlockState(pos), VALID_FRAME))
                    continue;
                // not enclosed, or bigger than any circle we allow
                if (Math.abs(a) >= MAX_DIAMETER || Math.abs(y) >= MAX_DIAMETER || found.size() >= maxCells || world.isOutsideBuildHeight(pos))
                    return this;
                found.add(key(a, y));
                queue.add(new int[] { a, y });
                minA = Math.min(minA, a);
                maxA = Math.max(maxA, a);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }

        int size = maxA - minA + 1;
        if (size != maxY - minY + 1 || size < MIN_DIAMETER || size > MAX_DIAMETER || found.size() != insideCount(size))
            return this;

        BlockPos corner = cell(blockPos, minA, minY);
        int portalBlocks = 0;
        for (int i = -1; i <= size; i++) {
            for (int j = -1; j <= size; j++) {
                BlockState state = world.getBlockState(cell(corner, i, j));
                if (isInside(i, j, size)) {
                    // the open space must be exactly the circle
                    if (!found.contains(key(i + minA, j + minY)))
                        return this;
                    if (CustomPortalHelper.isInstanceOfCustomPortal(state))
                        portalBlocks++;
                } else if (isFrame(i, j, size) && !VALID_FRAME.contains(state.getBlock())) {
                    return this;
                }
            }
        }

        this.lowerCorner = corner;
        this.diameter = size;
        this.foundPortalBlocks = portalBlocks;
        return this;
    }

    private static long key(int a, int y) {
        return ((long) a << 32) | (y & 0xFFFFFFFFL);
    }

    @Override
    public Optional<PortalFrameTester> getNewPortal(LevelAccessor worldAccess, BlockPos blockPos, Direction.Axis axis, Block... foundations) {
        return getOrEmpty(
            worldAccess,
            blockPos,
            areaHelper -> areaHelper.isValidFrame() && areaHelper.foundPortalBlocks == 0,
            axis,
            foundations
        );
    }

    @Override
    public Optional<PortalFrameTester> getOrEmpty(
        LevelAccessor worldAccess,
        BlockPos blockPos,
        Predicate<PortalFrameTester> predicate,
        Direction.Axis axis,
        Block... foundations
    ) {
        Optional<PortalFrameTester> optional = Optional.of(
            new CirclePortalAreaHelper().init(worldAccess, blockPos, axis, foundations)
        ).filter(predicate);
        if (optional.isPresent())
            return optional;

        Direction.Axis axis2 = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        return Optional.of(new CirclePortalAreaHelper().init(worldAccess, blockPos, axis2, foundations)).filter(predicate);
    }

    @Override
    public boolean isAlreadyLitPortalFrame() {
        return isValidFrame() && foundPortalBlocks == insideCount(diameter);
    }

    @Override
    public boolean isValidFrame() {
        return lowerCorner != null && diameter >= MIN_DIAMETER && diameter <= MAX_DIAMETER;
    }

    /**
     * For circles the forced width is the diameter. The forced height is ignored, a circle is as tall as it is wide,
     * so a height that differs from the width must not stop the portal from lighting.
     */
    @Override
    public boolean isRequestedSize(int attemptWidth, int attemptHeight) {
        return attemptWidth == 0 || diameter == attemptWidth;
    }

    @Override
    public BlockUtil.FoundRectangle getRectangle() {
        if (!isValidFrame())
            return new BlockUtil.FoundRectangle(lowerCorner, 1, 1);
        return new BlockUtil.FoundRectangle(lowerCorner.relative(axis, bottomRowStart(diameter)), diameter, diameter);
    }

    @Override
    public Direction.Axis getAxis1() {
        return axis;
    }

    @Override
    public Direction.Axis getAxis2() {
        return Direction.Axis.Y;
    }

    @Override
    public void lightPortal(Block frameBlock) {
        PortalLink link = CustomPortalApiRegistry.getPortalLinkFromBase(frameBlock);

        BlockState blockState = (link != null
            ? link.getPortalBlock().defaultBlockState()
            : PortalsBlocks.CUSTOM_PORTAL.get().defaultBlockState())
            .setValue(CustomPortalBlock.AXIS, axis)
            .setValue(CustomPortalBlock.PORTAL_TEXTURES, link != null ? link.portalTexture : PortalTextures.DEFAULT);

        for (int i = 0; i < diameter; i++)
            for (int j = 0; j < diameter; j++)
                if (isInside(i, j, diameter))
                    this.world.setBlock(cell(lowerCorner, i, j), blockState, 18);
    }

    @Override
    public BlockPos doesPortalFitAt(Level world, BlockPos attemptPos, Direction.Axis axis) {
        return doesPortalFitAt(world, attemptPos, axis, DEFAULT_DIAMETER, DEFAULT_DIAMETER);
    }

    @Override
    public BlockPos doesPortalFitAt(Level world, BlockPos attemptPos, Direction.Axis axis, int size1, int size2) {
        int size = clampDiameter(size1);
        for (int i = 0; i < size; i++) {
            BlockPos column = attemptPos.relative(axis, i);
            if (isInside(i, 0, size) && !canHoldPortal(world, column.below()))
                return null;
            for (int j = 0; j < size; j++) {
                if (!isEmptySpace(world.getBlockState(column.above(j))))
                    return null;
            }
        }
        return attemptPos;
    }

    @Override
    public void createPortal(Level world, BlockPos pos, BlockState frameBlock, Direction.Axis axis) {
        createPortal(world, pos, frameBlock, axis, DEFAULT_DIAMETER, DEFAULT_DIAMETER);
    }

    /** pos is the lowest corner of the square the circle sits in, the bottom of the frame goes one block below it */
    @Override
    public void createPortal(Level world, BlockPos pos, BlockState frameBlock, Direction.Axis axis, int size1, int size2) {
        int size = clampDiameter(size1);
        Direction.Axis rotatedAxis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;

        for (int i = -1; i <= size; i++) {
            for (int j = -1; j <= size; j++) {
                BlockPos target = pos.relative(axis, i).above(j);
                if (isFrame(i, j, size)) {
                    world.setBlockAndUpdate(target, frameBlock);
                } else if (isInside(i, j, size)) {
                    fillAirAroundPortal(world, target.relative(rotatedAxis, 1));
                    fillAirAroundPortal(world, target.relative(rotatedAxis, -1));
                    if (j == 0) {
                        placeLandingPad(world, target.below().relative(rotatedAxis, 1), frameBlock);
                        placeLandingPad(world, target.below().relative(rotatedAxis, -1), frameBlock);
                    }
                }
            }
        }
        // inits this instance based off of the newly created portal;
        this.lowerCorner = pos;
        this.diameter = size;
        this.axis = axis;
        this.world = world;
        this.foundPortalBlocks = insideCount(size);

        lightPortal(frameBlock.getBlock());
    }

    protected boolean isEmptySpace(BlockState blockState) {
        return blockState.canBeReplaced() && !blockState.liquid();
    }

    protected boolean canHoldPortal(Level world, BlockPos pos) {
        BlockState blockState = world.getBlockState(pos);
        return blockState.isSolid() && blockState.isRedstoneConductor(world, pos) && !isEmptySpace(blockState);
    }

    protected void fillAirAroundPortal(Level world, BlockPos pos) {
        if (world.getBlockState(pos).isSolid() || world.getBlockState(pos).isRedstoneConductor(world, pos))
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    protected void placeLandingPad(Level world, BlockPos pos, BlockState frameBlock) {
        if (!world.getBlockState(pos).isSolid())
            world.setBlockAndUpdate(pos, frameBlock);
    }

    /** How far across the portal the entity is (0 to 1), measured over the full width of the circle */
    @Override
    public Vec3 getEntityOffsetInPortal(BlockUtil.FoundRectangle arg, Entity entity, Direction.Axis portalAxis) {
        EntityDimensions entityDimensions = entity.getDimensions(entity.getPose());
        int size = arg.axis1Size;
        int start = bottomRowStart(size);
        double halfWidth = entityDimensions.width() / 2.0;

        double minX = arg.minCorner.getX() - (portalAxis == Direction.Axis.X ? start : 0) + halfWidth;
        double minZ = arg.minCorner.getZ() - (portalAxis == Direction.Axis.Z ? start : 0) + halfWidth;
        double span = Math.max(0.001, size - entityDimensions.width());

        double deltaX = Mth.clamp(Mth.inverseLerp(entity.getX(), minX, minX + span), 0.0, 1.0);
        double deltaZ = Mth.clamp(Mth.inverseLerp(entity.getZ(), minZ, minZ + span), 0.0, 1.0);
        return new Vec3(deltaX, 0, deltaZ);
    }

    /** Entities always arrive standing on the bottom row, the only row that is safe at every diameter */
    @Override
    public TeleportTransition getTPTargetInPortal(
        ServerLevel world,
        BlockUtil.FoundRectangle portalRect,
        Direction.Axis portalAxis,
        Vec3 prevOffset,
        Entity entity,
        PortalLink link
    ) {
        EntityDimensions entityDimensions = entity.getDimensions(entity.getPose());
        int size = portalRect.axis1Size;
        int rowWidth = size - 2 * bottomRowStart(size);
        double span = Math.max(0, rowWidth - entityDimensions.width());
        double offset = Mth.clamp(portalAxis == Direction.Axis.X ? prevOffset.x : prevOffset.z, 0.0, 1.0);
        double along = (rowWidth - span) / 2.0 + span * offset;

        double x = portalRect.minCorner.getX() + 0.5D;
        double z = portalRect.minCorner.getZ() + 0.5D;
        if (portalAxis == Direction.Axis.X)
            x = portalRect.minCorner.getX() + along;
        else
            z = portalRect.minCorner.getZ() + along;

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
            new Vec3(x, portalRect.minCorner.getY(), z),
            entity.getDeltaMovement(),
            entity.getYRot(),
            entity.getXRot(),
            post
        );
    }
}
