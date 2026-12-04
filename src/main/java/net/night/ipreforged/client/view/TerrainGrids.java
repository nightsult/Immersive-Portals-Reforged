package net.night.ipreforged.client.view;

//? if >=1.21.2 {
/*import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.compat.CompatMixinPlugin;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.mixin.client.SectionRenderDispatcherAccess;
//? if >=26.3 {
/^import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.ChunkLoadingRenderState;
import net.night.ipreforged.mixin.client.SectionOcclusionGraphAccess;

import java.util.function.Consumer;
^///?}

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

public final class TerrainGrids {

    private static final int MAX_GRIDS = 4;
    private static final double SHARE_DISTANCE = 64.0;
    private static final int EXTRA_RADIUS_CAP = 12;
    private static final long IDLE_NANOS = 30_000_000_000L;

    private static final Map<LevelRenderer, TerrainGrids> BY_RENDERER = new WeakHashMap<>();
    private static long frame;
    private static volatile AtomicReference<Vec3> pinnedFrom;

    private final LevelRenderer renderer;
    private final boolean enabled;
    private final TerrainGrid home = new TerrainGrid();
    private final List<TerrainGrid> grids = new ArrayList<>();
    private final Map<UUID, TerrainGrid> assigned = new HashMap<>();
    private volatile SectionOcclusionGraph[] graphs;
    private TerrainGrid active = home;
    //? if >=26.3 {
    /^private volatile SectionOcclusionGraph[] extraGraphs = new SectionOcclusionGraph[0];
    private LevelExtractor activeExtractor;
    ^///?}

    private TerrainGrids(LevelRenderer renderer) {
        this.renderer = renderer;
        this.enabled = !CompatMixinPlugin.terrainReplaced() && renderer instanceof TerrainGridHost;
        grids.add(home);
        if (enabled) {
            TerrainGridHost host = (TerrainGridHost) renderer;
            host.ipreforged$storeGrid(home);
            host.ipreforged$setGrids(this);
        }
        publishGraphs();
    }

    private static TerrainGrids of(LevelRenderer renderer) {
        return BY_RENDERER.computeIfAbsent(renderer, TerrainGrids::new);
    }

    static void assign(List<PortalSnapshot> views, Vec3D eye) {
        frame++;
        Map<RemoteLevelManager.RemoteWorld, List<PortalSnapshot>> byWorld = new LinkedHashMap<>();
        for (PortalSnapshot portal : views) {
            RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
            if (world != null) {
                byWorld.computeIfAbsent(world, w -> new ArrayList<>()).add(portal);
            }
        }
        byWorld.forEach((world, portals) -> of(world.renderer()).assign(world, portals, eye));
    }

    static TerrainGrid enter(RemoteLevelManager.RemoteWorld world, UUID portal) {
        TerrainGrids set = of(world.renderer());
        TerrainGrid grid = set.assigned.get(portal);
        if (grid == null || !set.grids.contains(grid)) {
            grid = set.home;
        }
        set.swapTo(grid, world);
        pinnedFrom = set.grids.size() > 1 ? set.dispatcherCamera() : null;
        return grid;
    }

    static void exit(RemoteLevelManager.RemoteWorld world) {
        pinnedFrom = null;
        TerrainGrids set = BY_RENDERER.get(world.renderer());
        if (set != null) {
            set.swapTo(set.home, world);
        }
    }

    static boolean anyGrid(RemoteLevelManager.RemoteWorld world, BooleanSupplier check) {
        TerrainGrids set = BY_RENDERER.get(world.renderer());
        if (set == null || set.grids.size() == 1) {
            return check.getAsBoolean();
        }
        try {
            for (TerrainGrid grid : set.grids) {
                set.swapTo(grid, world);
                if (check.getAsBoolean()) {
                    return true;
                }
            }
            return false;
        } finally {
            set.swapTo(set.home, world);
        }
    }

    static int index(RemoteLevelManager.RemoteWorld world, TerrainGrid grid) {
        TerrainGrids set = BY_RENDERER.get(world.renderer());
        return set == null ? -1 : set.grids.indexOf(grid);
    }

    static void release(LevelRenderer renderer) {
        TerrainGrids set = BY_RENDERER.remove(renderer);
        if (set != null) {
            set.reset();
            if (set.enabled) {
                ((TerrainGridHost) renderer).ipreforged$setGrids(null);
            }
        }
    }

    public static Vec3 taskCamera() {
        AtomicReference<Vec3> from = pinnedFrom;
        return from == null ? null : from.get();
    }

    public boolean hasExtras() {
        return grids.size() > 1;
    }

    public List<TerrainGrid> grids() {
        return grids;
    }

    public TerrainGrid active() {
        return active;
    }

    public SectionOcclusionGraph[] graphs() {
        return graphs;
    }

    public void reset() {
        if (!enabled) {
            return;
        }
        if (active != home) {
            ((TerrainGridHost) renderer).ipreforged$loadGrid(home);
            //? if >=26.3 {
            /^if (activeExtractor != null) {
                ((TerrainGridState) activeExtractor).ipreforged$loadGrid(home);
            }
            ^///?}
            active = home;
        }
        while (grids.size() > 1) {
            release(grids.get(grids.size() - 1));
        }
        assigned.clear();
    }

    //? if >=26.3 {
    /^public void shareChunkLoading(SectionOcclusionGraph updated, ChunkLoadingRenderState loading) {
        if (loading.addedLoadedChunks == null || loading.removedLoadedChunks == null
            || loading.addedEmptySections == null || loading.removedEmptySections == null) {
            return;
        }
        for (TerrainGrid grid : grids) {
            if (grid.graph != updated && grid.graph != null) {
                grid.graph.updateLoadedChunks(loading.addedLoadedChunks, loading.removedLoadedChunks);
                grid.graph.updateEmptySections(loading.addedEmptySections, loading.removedEmptySections);
            }
        }
    }
    ^///?}

    private void assign(RemoteLevelManager.RemoteWorld world, List<PortalSnapshot> portals, Vec3D eye) {
        long now = System.nanoTime();
        assigned.clear();
        List<Vec3D> eyes = new ArrayList<>(portals.size());
        for (PortalSnapshot portal : portals) {
            eyes.add(portal.warp().applyPoint(eye));
        }
        for (int i = 0; i < portals.size(); i++) {
            UUID id = portals.get(i).id();
            for (TerrainGrid grid : grids) {
                if (id.equals(grid.leader) && grid.claimedFrame != frame) {
                    claim(grid, id, eyes.get(i), now);
                    break;
                }
            }
        }
        for (int i = 0; i < portals.size(); i++) {
            UUID id = portals.get(i).id();
            if (assigned.containsKey(id)) {
                continue;
            }
            Vec3D at = eyes.get(i);
            TerrainGrid shared = nearest(at, true);
            if (shared != null && shared.anchor.distanceTo(at) <= SHARE_DISTANCE) {
                assigned.put(id, shared);
                continue;
            }
            TerrainGrid free = nearest(at, false);
            if (free != null && free.anchor.distanceTo(at) > SHARE_DISTANCE) {
                free = null;
            }
            if (free == null) {
                free = unplaced();
            }
            if (free == null && enabled && grids.size() < MAX_GRIDS) {
                free = addGrid(world);
            }
            if (free == null) {
                free = leastRecentlyUsed();
            }
            if (free != null) {
                if (!id.equals(free.leader)) {
                    free.culledFor = null;
                }
                claim(free, id, at, now);
            } else {
                assigned.put(id, shared != null ? shared : home);
            }
        }
        releaseIdle(now);
    }

    private void claim(TerrainGrid grid, UUID leader, Vec3D at, long now) {
        grid.leader = leader;
        grid.claimedFrame = frame;
        grid.anchor = at;
        grid.lastUsed = now;
        assigned.put(leader, grid);
    }

    private TerrainGrid nearest(Vec3D at, boolean claimed) {
        TerrainGrid best = null;
        double bestDistance = Double.MAX_VALUE;
        for (TerrainGrid grid : grids) {
            if (grid.anchor == null || (grid.claimedFrame == frame) != claimed) {
                continue;
            }
            double d = grid.anchor.distanceSquaredTo(at);
            if (d < bestDistance) {
                bestDistance = d;
                best = grid;
            }
        }
        return best;
    }

    private TerrainGrid unplaced() {
        for (TerrainGrid grid : grids) {
            if (grid.anchor == null && grid.claimedFrame != frame) {
                return grid;
            }
        }
        return null;
    }

    private TerrainGrid leastRecentlyUsed() {
        TerrainGrid best = null;
        for (TerrainGrid grid : grids) {
            if (grid.claimedFrame != frame && (best == null || grid.lastUsed < best.lastUsed)) {
                best = grid;
            }
        }
        return best;
    }

    private void releaseIdle(long now) {
        for (int i = grids.size() - 1; i > 0; i--) {
            TerrainGrid grid = grids.get(i);
            if (grid.claimedFrame != frame && now - grid.lastUsed > IDLE_NANOS) {
                release(grid);
            }
        }
    }

    private TerrainGrid addGrid(RemoteLevelManager.RemoteWorld world) {
        //? if >=26.3 {
        /^SectionRenderDispatcher dispatcher = renderer.sectionRenderDispatcher();
        ^///?} else {
        SectionRenderDispatcher dispatcher = renderer.getSectionRenderDispatcher();
        //?}
        ClientLevel level = world.level();
        if (dispatcher == null || level == null || active != home) {
            return null;
        }
        int radius = Math.min(Minecraft.getInstance().options.getEffectiveRenderDistance(), EXTRA_RADIUS_CAP);
        TerrainGrid grid = new TerrainGrid();
        grid.graph = new SectionOcclusionGraph();
        grid.visibleSections = new ObjectArrayList<>(1024);
        grid.nearbyVisibleSections = new ObjectArrayList<>(64);
        //? if >=26.3 {
        /^grid.viewArea = new ViewArea(dispatcher, level.getMinY(), level.getMaxY(), level.getMinSectionY(), level.getMaxSectionY(),
            radius, grid.graph);
        grid.graph.waitAndReset(grid.viewArea);
        SectionOcclusionGraphAccess homeGraph = (SectionOcclusionGraphAccess) home.graph;
        grid.graph.updateLoadedChunks(homeGraph.ipreforged$loadedChunks(), new LongOpenHashSet());
        grid.graph.updateEmptySections(homeGraph.ipreforged$emptySections(), new LongOpenHashSet());
        grid.sectionUpdateTracker = new SectionUpdateTracker(level, radius);
        shareMeshUpdates(dispatcher);
        ^///?} else {
        grid.viewArea = new ViewArea(dispatcher, level, radius, renderer);
        grid.graph.waitAndReset(grid.viewArea);
        //?}
        grids.add(grid);
        publishGraphs();
        return grid;
    }

    private void release(TerrainGrid grid) {
        grids.remove(grid);
        publishGraphs();
        if (grid.viewArea != null) {
            grid.viewArea.releaseAllBuffers();
            grid.viewArea = null;
        }
        grid.visibleSections.clear();
        grid.nearbyVisibleSections.clear();
    }

    private void publishGraphs() {
        if (!enabled) {
            graphs = new SectionOcclusionGraph[0];
            return;
        }
        SectionOcclusionGraph[] all = new SectionOcclusionGraph[grids.size()];
        for (int i = 0; i < all.length; i++) {
            all[i] = grids.get(i).graph;
        }
        graphs = all;
        //? if >=26.3 {
        /^SectionOcclusionGraph[] extras = new SectionOcclusionGraph[all.length - 1];
        System.arraycopy(all, 1, extras, 0, extras.length);
        extraGraphs = extras;
        ^///?}
    }

    private void swapTo(TerrainGrid grid, RemoteLevelManager.RemoteWorld world) {
        if (!enabled || grid == active) {
            return;
        }
        TerrainGridHost host = (TerrainGridHost) renderer;
        host.ipreforged$storeGrid(active);
        //? if >=26.3 {
        /^LevelExtractor extractor = world.kit().extractor;
        ((TerrainGridState) extractor).ipreforged$storeGrid(active);
        ((TerrainGridState) extractor).ipreforged$loadGrid(grid);
        activeExtractor = extractor;
        ^///?}
        host.ipreforged$loadGrid(grid);
        active = grid;
    }

    private AtomicReference<Vec3> dispatcherCamera() {
        //? if >=26.3 {
        /^SectionRenderDispatcher dispatcher = renderer.sectionRenderDispatcher();
        ^///?} else {
        SectionRenderDispatcher dispatcher = renderer.getSectionRenderDispatcher();
        //?}
        return dispatcher == null || !enabled ? null : ((SectionRenderDispatcherAccess) dispatcher).ipreforged$cameraPosition();
    }

    //? if >=26.3 {
    /^private void shareMeshUpdates(SectionRenderDispatcher dispatcher) {
        SectionRenderDispatcherAccess access = (SectionRenderDispatcherAccess) dispatcher;
        Consumer<SectionRenderDispatcher.RenderSection> current = access.ipreforged$onSectionMeshUpdate();
        if (current instanceof MeshUpdates updates) {
            if (updates.grids == this) {
                return;
            }
            current = updates.original;
        }
        access.ipreforged$setOnSectionMeshUpdate(new MeshUpdates(current, this));
    }

    private record MeshUpdates(Consumer<SectionRenderDispatcher.RenderSection> original, TerrainGrids grids)
        implements Consumer<SectionRenderDispatcher.RenderSection> {

        @Override
        public void accept(SectionRenderDispatcher.RenderSection section) {
            original.accept(section);
            for (SectionOcclusionGraph graph : grids.extraGraphs) {
                graph.schedulePropagationFrom(section);
            }
        }
    }
    ^///?}
}
*///?} else {
public final class TerrainGrids {

    private TerrainGrids() {
    }
}
//?}
