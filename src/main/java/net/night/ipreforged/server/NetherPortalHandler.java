package net.night.ipreforged.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.event.PortalEvents;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.core.geom.CellMask2D;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalGroupLayout;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.frame.FrameScan;
import net.night.ipreforged.core.frame.FrameScanner;
import net.night.ipreforged.core.frame.FrameTemplate;
import net.night.ipreforged.core.frame.Placement;
import net.night.ipreforged.core.frame.PlacementSearch;
import net.night.ipreforged.core.frame.PlaneAxis;
import net.night.ipreforged.core.frame.ScanLimits;
import net.night.ipreforged.core.frame.BlockKind;
import net.night.ipreforged.core.frame.BlockLookup;
import net.night.ipreforged.portal.PortalLightBlock;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.portal.PortalGroups;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class NetherPortalHandler {

    private static final ScanLimits LIMITS = ScanLimits.NETHER_LIKE;
    private static final List<PlaneAxis> VERTICAL = List.of(PlaneAxis.Z, PlaneAxis.X);
    private static final int SEARCH_RADIUS = 16;
    private static final int GATE_FLAGS = PortalFlags.DEFAULTS | PortalFlags.FRAME_BOUND;

    private NetherPortalHandler() {
    }

    public static boolean ignite(ServerLevel level, BlockPos firePos) {
        long started = System.nanoTime();
        ServerLevel target = otherSide(level);
        if (target == null) {
            return false;
        }
        Optional<FrameScan> found = FrameScanner.scanAny(blockLookup(level), firePos.getX(), firePos.getY(), firePos.getZ(),
            VERTICAL, LIMITS);
        if (found.isEmpty()) {
            return false;
        }
        FrameScan scan = found.get();
        if (holdsPortal(level, scan)) {
            clearFire(level, scan);
            return true;
        }
        Placement placement;
        try {
            placement = placeCounterpart(level, target, scan);
        } catch (RuntimeException e) {
            Reforged.LOG.error("Could not place the other side of a portal frame at {}", firePos, e);
            Reforged.PROFILER.reportError("gates", e);
            return false;
        }
        build(target, placement);
        clearFire(level, scan);

        FrameScan exit = placement.asScan();
        PortalSnapshot primary = PortalSnapshot.create(UUID.randomUUID(), Convert.dimensionId(level.dimension()),
            scan.surfaceFrame(), scan.surfaceShape(), Convert.dimensionId(target.dimension()), exit.center(),
            Quat.IDENTITY, 1.0, GATE_FLAGS);
        Map<GroupRole, PortalSnapshot> members = PortalGroupLayout.layout(primary, true, true);
        UUID group = PortalGroups.spawn(level.getServer(), members, null);
        fillLight(level, members.get(GroupRole.PRIMARY));
        fillLight(target, members.get(GroupRole.REVERSE));
        long took = System.nanoTime() - started;
        Reforged.PROFILER.record("gates", took);
        Reforged.LOG.info("Lit an immersive portal: {} {}x{} at {} <-> {} at {} (group {}{}, {} ms)",
            Convert.dimensionId(level.dimension()), scan.width(), scan.height(), scan.center(),
            Convert.dimensionId(target.dimension()), exit.center(), group, placement.forced() ? ", forced placement" : "",
            took / 1_000_000L);
        return true;
    }

    public static boolean frameIntact(ServerLevel level, PortalSnapshot portal) {
        PlaneAxis axis = axisOf(portal.frame().normal());
        if (axis == null) {
            return true;
        }
        Shape2D shape = portal.shape();
        Rect2D bounds = shape.bounds();
        for (double v = bounds.minV() + 0.5; v < bounds.maxV(); v += 1.0) {
            for (double u = bounds.minU() + 0.5; u < bounds.maxU(); u += 1.0) {
                if (!shape.contains(u, v)) {
                    continue;
                }
                Vec3D p = portal.frame().toWorld(u, v, 0);
                Optional<FrameScan> scan = FrameScanner.scan(blockLookup(level), Mth.floor(p.x()), Mth.floor(p.y()),
                    Mth.floor(p.z()), axis, LIMITS);
                return scan.isPresent() && scan.get().interior().count() == Math.round(shape.area());
            }
        }
        return true;
    }

    public static void breakGate(ServerLevel level, UUID group) {
        int removed = PortalGroups.remove(level.getServer(), group, PortalEvents.RemovalCause.FRAME_BROKEN);
        Reforged.LOG.info("Portal frame broken: removed {} portal(s) of group {}", removed, group);
    }

    public static int fillLight(ServerLevel level, PortalSnapshot portal) {
        BlockState light = ReforgedContent.portalLight().defaultBlockState();
        int filled = 0;
        for (BlockPos pos : openingCells(portal)) {
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, light, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                filled++;
            }
        }
        return filled;
    }

    public static void clearLight(ServerLevel level, PortalSnapshot portal) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : openingCells(portal)) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(ReforgedContent.portalLight())) {
                level.setBlock(pos, air, Block.UPDATE_ALL);
            }
        }
    }

    public static List<BlockPos> openingCells(PortalSnapshot portal) {
        if (axisOf(portal.frame().normal()) == null) {
            return List.of();
        }
        Shape2D shape = portal.shape();
        Rect2D bounds = shape.bounds();
        List<BlockPos> cells = new ArrayList<>();
        for (double v = bounds.minV() + 0.5; v < bounds.maxV(); v += 1.0) {
            for (double u = bounds.minU() + 0.5; u < bounds.maxU(); u += 1.0) {
                if (shape.contains(u, v)) {
                    Vec3D p = portal.frame().toWorld(u, v, 0);
                    cells.add(BlockPos.containing(p.x(), p.y(), p.z()));
                }
            }
        }
        return cells;
    }

    private static Placement placeCounterpart(ServerLevel level, ServerLevel target, FrameScan scan) {
        double scale = DimensionType.getTeleportationScale(level.dimensionType(), target.dimensionType());
        Vec3D c = scan.center();
        int x = Mth.floor(c.x() * scale);
        int z = Mth.floor(c.z() * scale);
        int y = Mth.floor(c.y());
        int minY = minY(target) + 1;
        int maxY = maxY(target) - 1;
        if (target.dimension() == Level.NETHER) {
            minY = Math.max(minY, 32);
            maxY = Math.min(maxY, 121);
        } else {
            target.getChunk(x >> 4, z >> 4);
            y = target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        y = Math.max(minY, Math.min(maxY, y));
        FrameTemplate template = FrameTemplate.of(scan, true);
        PlacementSearch search = new PlacementSearch(List.of(template), x, y, z,
            new PlacementSearch.Rules(SEARCH_RADIUS, 1, 24, minY, maxY, true, 2.0, 8.0));
        return search.runToCompletion(targetProbe(target)).orElseThrow();
    }

    private static void build(ServerLevel level, Placement placement) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        for (int[] p : placement.clearanceCells()) {
            set(level, p, air);
        }
        for (int[] p : placement.interiorCells()) {
            set(level, p, air);
        }
        for (int[] p : placement.platformCells()) {
            set(level, p, obsidian);
        }
        for (int[] p : placement.frameCells()) {
            set(level, p, obsidian);
        }
    }

    private static void set(ServerLevel level, int[] p, BlockState state) {
        BlockPos pos = new BlockPos(p[0], p[1], p[2]);
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, 3);
        }
    }

    private static ServerLevel otherSide(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            return level.getServer().getLevel(Level.NETHER);
        }
        if (level.dimension() == Level.NETHER) {
            return level.getServer().getLevel(Level.OVERWORLD);
        }
        return null;
    }

    private static BlockLookup blockLookup(ServerLevel level) {
        Block light = ReforgedContent.portalLight();
        return (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.is(Blocks.OBSIDIAN)) {
                return BlockKind.FRAME;
            }
            return state.isAir() || state.is(BlockTags.FIRE) || state.is(light) ? BlockKind.OPEN : BlockKind.SOLID;
        };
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

    private static boolean holdsPortal(ServerLevel level, FrameScan scan) {
        Vec3D c = scan.center();
        AABB box = new AABB(c.x() - 0.75, c.y() - 0.75, c.z() - 0.75, c.x() + 0.75, c.y() + 0.75, c.z() + 0.75);
        for (PortalEntity portal : level.getEntitiesOfClass(PortalEntity.class, box)) {
            if (portal.spec() != null && PortalFlags.has(portal.spec().flags(), PortalFlags.FRAME_BOUND)) {
                return true;
            }
        }
        return false;
    }

    private static void clearFire(ServerLevel level, FrameScan scan) {
        CellMask2D interior = scan.interior();
        PlaneAxis axis = scan.axis();
        for (int b = 0; b < interior.height(); b++) {
            for (int a = 0; a < interior.width(); a++) {
                if (!interior.get(a, b)) {
                    continue;
                }
                int ca = scan.minA() + a;
                int cb = scan.minB() + b;
                BlockPos pos = new BlockPos(axis.worldX(ca, cb, scan.plane()), axis.worldY(ca, cb, scan.plane()),
                    axis.worldZ(ca, cb, scan.plane()));
                if (level.getBlockState(pos).is(BlockTags.FIRE)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static PlaneAxis axisOf(Vec3D normal) {
        if (Math.abs(normal.x()) > 0.99) {
            return PlaneAxis.X;
        }
        if (Math.abs(normal.z()) > 0.99) {
            return PlaneAxis.Z;
        }
        if (Math.abs(normal.y()) > 0.99) {
            return PlaneAxis.Y;
        }
        return null;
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
