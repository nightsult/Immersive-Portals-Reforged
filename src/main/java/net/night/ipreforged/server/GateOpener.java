package net.night.ipreforged.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.core.frame.BlockKind;
import net.night.ipreforged.core.frame.BlockLookup;
import net.night.ipreforged.core.frame.FrameScan;
import net.night.ipreforged.core.frame.FrameTemplate;
import net.night.ipreforged.core.frame.Placement;
import net.night.ipreforged.core.frame.PlacementSearch;
import net.night.ipreforged.core.frame.PlaneAxis;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalGroupLayout;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalGroups;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Opens a gate: finds room for the other side, builds its frame and spawns the linked portals. */
public final class GateOpener {

    private static final int SEARCH_RADIUS = 16;
    private static final int LAND_STEP = 24;
    private static final int LAND_RINGS = 2;

    private GateOpener() {
    }

    /** Returns the new portal group, or null when the other side could not be placed (nothing is changed then). */
    public static UUID open(ServerLevel level, ServerLevel target, FrameScan scan, BlockState frame, int flags) {
        long started = System.nanoTime();
        boolean flat = !scan.axis().isVertical();
        Placement placement;
        try {
            placement = placeCounterpart(level, target, scan);
        } catch (RuntimeException e) {
            Reforged.LOG.error("Could not place the other side of a portal frame at {}", scan.center(), e);
            Reforged.PROFILER.reportError("gates", e);
            return null;
        }
        build(target, placement, frame);
        NetherPortalHandler.clearFire(level, scan);
        FrameScan exit = placement.asScan();
        PortalSnapshot primary;
        if (flat) {
            // A pool faces up on both sides: half a turn takes "down into it" to "up out of it".
            flags = PortalFlags.with(PortalFlags.with(flags, PortalFlags.TELEPORTABLE, false), PortalFlags.STEP_IN, true);
            floor(level, scan, frame);
            floor(target, exit, frame);
            primary = PortalSnapshot.create(UUID.randomUUID(), Convert.dimensionId(level.dimension()),
                scan.surfaceFrame().reversed(), scan.surfaceShape().scaled(-1, 1), Convert.dimensionId(target.dimension()),
                exit.center(), Quat.axisAngleDegrees(Vec3D.UNIT_Z, 180.0), 1.0, flags);
        } else {
            primary = PortalSnapshot.create(UUID.randomUUID(), Convert.dimensionId(level.dimension()),
                scan.surfaceFrame(), scan.surfaceShape(), Convert.dimensionId(target.dimension()), exit.center(),
                Quat.IDENTITY, 1.0, flags);
        }
        Map<GroupRole, PortalSnapshot> members = PortalGroupLayout.layout(primary, true, !flat);
        UUID group = PortalGroups.spawn(level.getServer(), members, null);
        NetherPortalHandler.fillLight(level, members.get(GroupRole.PRIMARY));
        NetherPortalHandler.fillLight(target, members.get(GroupRole.REVERSE));
        long took = System.nanoTime() - started;
        Reforged.PROFILER.record("gates", took);
        Reforged.LOG.info("Lit an immersive portal: {} {}x{} at {} <-> {} at {} (group {}{}, {} ms)",
            Convert.dimensionId(level.dimension()), scan.width(), scan.height(), scan.center(),
            Convert.dimensionId(target.dimension()), exit.center(), group, placement.forced() ? ", forced placement" : "",
            took / 1_000_000L);
        return group;
    }

    private static Placement placeCounterpart(ServerLevel level, ServerLevel target, FrameScan scan) {
        double scale = DimensionType.getTeleportationScale(level.dimensionType(), target.dimensionType());
        Vec3D c = scan.center();
        int x = Mth.floor(c.x() * scale);
        int z = Mth.floor(c.z() * scale);
        int y = Mth.floor(c.y());
        int minY = minY(target) + 1;
        int maxY = maxY(target) - 1;
        int window = 24;
        if (target.dimension() == Level.NETHER) {
            minY = Math.max(minY, 32);
            maxY = Math.min(maxY, 121);
        } else if (target.dimensionType().hasCeiling()) {
            int bottom = minY(target);
            minY = bottom + 6;
            maxY = Math.max(minY + 8, Math.min(maxY, bottom + target.dimensionType().logicalHeight() - 6));
            window = 64;
        } else {
            int[] land = findLand(target, x, z);
            if (land != null) {
                x = land[0];
                z = land[1];
                y = land[2];
            } else {
                y = Math.max(minY + 32, Math.min(maxY - 32, y));
            }
        }
        y = Math.max(minY, Math.min(maxY, y));
        if (!scan.axis().isVertical()) {
            return placeFlat(target, FrameTemplate.of(scan, true).mirrored(), x, y, z, minY, maxY, window);
        }
        PlacementSearch search = new PlacementSearch(List.of(FrameTemplate.of(scan, true)), x, y, z,
            new PlacementSearch.Rules(SEARCH_RADIUS, 1, window, minY, maxY, true, 2.0, 8.0));
        return search.runToCompletion(targetProbe(target)).orElseThrow();
    }

    /** The surface at a column, or at the nearest sampled column with ground when the column itself is void. */
    private static int[] findLand(ServerLevel level, int x, int z) {
        for (int ring = 0; ring <= LAND_RINGS; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }
                    int cx = x + dx * LAND_STEP;
                    int cz = z + dz * LAND_STEP;
                    level.getChunk(cx >> 4, cz >> 4);
                    int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
                    if (top > minY(level) + 1) {
                        return new int[]{cx, cz, top};
                    }
                }
            }
        }
        return null;
    }

    private static Placement placeFlat(ServerLevel level, FrameTemplate template, int x, int y, int z, int minY, int maxY,
                                       int window) {
        BlockLookup probe = targetProbe(level);
        for (int ring = 0; ring <= SEARCH_RADIUS; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }
                    for (int step = 0; step <= window * 2; step++) {
                        int feet = y + ((step & 1) == 0 ? step / 2 : -(step + 1) / 2);
                        if (feet <= minY + 1 || feet >= maxY - 3) {
                            continue;
                        }
                        Placement placement = new Placement(template, x + dx - template.width() / 2,
                            z + dz - template.height() / 2, feet - 1, false, ring);
                        if (onFlatGround(probe, placement, x + dx, feet, z + dz)) {
                            return placement;
                        }
                    }
                }
            }
        }
        return new Placement(template, x - template.width() / 2, z - template.height() / 2, y - 1, true, Double.MAX_VALUE);
    }

    private static boolean onFlatGround(BlockLookup probe, Placement placement, int x, int feet, int z) {
        if (!standable(probe, x, feet, z)) {
            return false;
        }
        for (int[] p : placement.interiorCells()) {
            if (!standable(probe, p[0], feet, p[2])) {
                return false;
            }
        }
        for (int[] p : placement.frameCells()) {
            if (!standable(probe, p[0], feet, p[2])) {
                return false;
            }
        }
        return true;
    }

    private static boolean standable(BlockLookup probe, int x, int feet, int z) {
        return probe.classify(x, feet - 1, z) != BlockKind.OPEN && probe.classify(x, feet, z) == BlockKind.OPEN
            && probe.classify(x, feet + 1, z) == BlockKind.OPEN;
    }

    private static void build(ServerLevel level, Placement placement, BlockState frame) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int[] p : placement.clearanceCells()) {
            set(level, p, air);
        }
        for (int[] p : placement.interiorCells()) {
            set(level, p, air);
        }
        for (int[] p : placement.platformCells()) {
            set(level, p, frame);
        }
        for (int[] p : placement.frameCells()) {
            set(level, p, frame);
            if (placement.forced() && !placement.template().axis().isVertical()) {
                set(level, new int[]{p[0], p[1] + 1, p[2]}, air);
                set(level, new int[]{p[0], p[1] + 2, p[2]}, air);
            }
        }
    }

    /** A pool needs a bottom to stand on; whatever is solid there already stays. */
    private static void floor(ServerLevel level, FrameScan scan, BlockState frame) {
        PlaneAxis axis = scan.axis();
        FrameTemplate.of(scan, false).forEachInteriorCell((a, b) -> {
            int ca = scan.minA() + a;
            int cb = scan.minB() + b;
            int cc = scan.plane() - 1;
            BlockPos below = new BlockPos(axis.worldX(ca, cb, cc), axis.worldY(ca, cb, cc), axis.worldZ(ca, cb, cc));
            if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                level.setBlock(below, frame, 3);
            }
        });
    }

    private static void set(ServerLevel level, int[] p, BlockState state) {
        BlockPos pos = new BlockPos(p[0], p[1], p[2]);
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, 3);
        }
    }

    private static BlockLookup targetProbe(ServerLevel level) {
        return (x, y, z) -> {
            if (y < minY(level) || y >= maxY(level)) {
                return BlockKind.SOLID;
            }
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.is(Blocks.OBSIDIAN)) {
                return BlockKind.FRAME;
            }
            if (state.isAir() || (state.canBeReplaced() && state.getFluidState().isEmpty())) {
                return BlockKind.OPEN;
            }
            return BlockKind.SOLID;
        };
    }

    private static int minY(ServerLevel level) {
        //? if >=1.21.2 {
        /*return level.getMinY();
        *///?} else {
        return level.getMinBuildHeight();
        //?}
    }

    private static int maxY(ServerLevel level) {
        //? if >=1.21.2 {
        /*return level.getMaxY();
        *///?} else {
        return level.getMaxBuildHeight();
        //?}
    }
}
