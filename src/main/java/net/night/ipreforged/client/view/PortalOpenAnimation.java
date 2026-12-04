package net.night.ipreforged.client.view;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalOpenAnimation {

    private static final long OPEN_NANOS = 600_000_000L;
    private static final long MAX_FORMING_NANOS = 4_000_000_000L;
    private static final int CHUNK_RADIUS = 1;
    private static final double PROBE_DEPTH = 2.0;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        final long firstSeen = System.nanoTime();
        long openedAt = -1L;
    }

    private PortalOpenAnimation() {
    }

    static float openness(PortalSnapshot portal, RemoteLevelManager.RemoteWorld world) {
        long now = System.nanoTime();
        State state = STATES.get(portal.id());
        if (state == null) {
            state = new State();
            if (isReady(portal, world)) {
                state.openedAt = now - OPEN_NANOS;
            }
            STATES.put(portal.id(), state);
        } else if (state.openedAt < 0 && (isReady(portal, world) || now - state.firstSeen > MAX_FORMING_NANOS)) {
            state.openedAt = now;
        }
        if (state.openedAt < 0) {
            return 0.0F;
        }
        double t = Math.min(1.0, (now - state.openedAt) / (double) OPEN_NANOS);
        return (float) Math.sin(t * Math.PI / 2.0);
    }

    public static boolean isForming(UUID portal) {
        State state = STATES.get(portal);
        return state != null && state.openedAt < 0;
    }

    public static boolean isOpening(UUID portal) {
        State state = STATES.get(portal);
        return state != null && state.openedAt >= 0 && System.nanoTime() - state.openedAt < OPEN_NANOS;
    }

    public static void clear() {
        STATES.clear();
    }

    private static boolean isReady(PortalSnapshot portal, RemoteLevelManager.RemoteWorld world) {
        if (world == null) {
            return false;
        }
        Rect2D b = portal.shape().bounds();
        Vec3D centre = portal.warp().applyPoint(portal.frame().toWorld((b.minU() + b.maxU()) / 2.0, (b.minV() + b.maxV()) / 2.0, 0.0));
        Vec3D beyond = portal.warp().applyDirection(portal.frame().normal()).negate();
        Vec3D probe = centre.addScaled(beyond, PROBE_DEPTH);
        BlockPos pos = BlockPos.containing(probe.x(), probe.y(), probe.z());
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
            for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
                if (!world.level().hasChunk(cx + dx, cz + dz)) {
                    return false;
                }
            }
        }
        LevelRenderer renderer = world.renderer();
        //? if >=26.3 {
        /*return TerrainGrids.anyGrid(world, () -> renderer.isSectionCompiledAndVisible(pos, 0L));
        *///?} elif >=1.21.2 {
        /*return TerrainGrids.anyGrid(world, () -> renderer.isSectionCompiledAndVisible(pos));
        *///?} elif =1.21.1 {
        return renderer.isSectionCompiled(pos);
        //?} else {
        /*return renderer.isChunkCompiled(pos);
        *///?}
    }
}
