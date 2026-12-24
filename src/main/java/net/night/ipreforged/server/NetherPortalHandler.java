package net.night.ipreforged.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.event.PortalEvents;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.core.geom.CellMask2D;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.frame.FrameScan;
import net.night.ipreforged.core.frame.FrameScanner;
import net.night.ipreforged.core.frame.PlaneAxis;
import net.night.ipreforged.core.frame.ScanLimits;
import net.night.ipreforged.core.frame.BlockKind;
import net.night.ipreforged.core.frame.BlockLookup;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.portal.PortalLightBlock;
import net.night.ipreforged.portal.PortalGroups;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class NetherPortalHandler {

    static final ScanLimits LIMITS = ScanLimits.NETHER_LIKE;
    private static final List<PlaneAxis> VERTICAL = List.of(PlaneAxis.Z, PlaneAxis.X);
    static final int GATE_FLAGS = PortalFlags.DEFAULTS | PortalFlags.FRAME_BOUND;

    private NetherPortalHandler() {
    }

    public static boolean ignite(ServerLevel level, BlockPos firePos) {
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
        return GateOpener.open(level, target, scan, Blocks.OBSIDIAN.defaultBlockState(), GATE_FLAGS) != null;
    }

    public static boolean frameIntact(ServerLevel level, PortalSnapshot portal) {
        PlaneAxis axis = axisOf(portal.frame().normal());
        if (axis == null) {
            return true;
        }
        BlockLookup lookup = portal.hasFlag(PortalFlags.ANY_FRAME) ? anyFrame(level) : blockLookup(level);
        Shape2D shape = portal.shape();
        Rect2D bounds = shape.bounds();
        for (double v = bounds.minV() + 0.5; v < bounds.maxV(); v += 1.0) {
            for (double u = bounds.minU() + 0.5; u < bounds.maxU(); u += 1.0) {
                if (!shape.contains(u, v)) {
                    continue;
                }
                Vec3D p = portal.frame().toWorld(u, v, 0);
                Optional<FrameScan> scan = FrameScanner.scan(lookup, Mth.floor(p.x()), Mth.floor(p.y()),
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

    /** Light placed while the terrain around it was still being generated can stay uncomputed, and is saved that way. */
    public static void repairLight(ServerLevel level, PortalSnapshot portal) {
        int dark = 0;
        for (BlockPos pos : openingCells(portal)) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(ReforgedContent.portalLight())
                && level.getBrightness(LightLayer.BLOCK, pos) < PortalLightBlock.GLOW) {
                level.getChunkSource().getLightEngine().checkBlock(pos);
                dark++;
            }
        }
        if (dark > 0) {
            Reforged.LOG.info("The opening of portal {} was dark in {} place(s); its light is computed again", portal.id(), dark);
        }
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

    /** For frames of any material: whatever is not open is part of the frame. */
    private static BlockLookup anyFrame(ServerLevel level) {
        Block light = ReforgedContent.portalLight();
        return (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            return state.isAir() || state.is(BlockTags.FIRE) || state.is(light) ? BlockKind.OPEN : BlockKind.FRAME;
        };
    }

    static boolean holdsPortal(ServerLevel level, FrameScan scan) {
        Vec3D c = scan.center();
        AABB box = new AABB(c.x() - 0.75, c.y() - 0.75, c.z() - 0.75, c.x() + 0.75, c.y() + 0.75, c.z() + 0.75);
        for (PortalEntity portal : level.getEntitiesOfClass(PortalEntity.class, box)) {
            if (portal.spec() != null && PortalFlags.has(portal.spec().flags(), PortalFlags.FRAME_BOUND)) {
                return true;
            }
        }
        return false;
    }

    static void clearFire(ServerLevel level, FrameScan scan) {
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
}
