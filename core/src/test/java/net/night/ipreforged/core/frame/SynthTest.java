package net.night.ipreforged.core.frame;

import net.night.ipreforged.core.geom.RectShape;
import net.night.ipreforged.core.math.Vec3D;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SynthTest {

    static final class FakeWorld implements BlockLookup {
        final Map<Long, BlockKind> blocks = new HashMap<>();
        final Set<Long> unloadedChunks = new HashSet<>();
        int groundY = 64;

        static long key(int x, int y, int z) {
            return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | (y & 0xFFF);
        }

        void put(int x, int y, int z, BlockKind c) {
            blocks.put(key(x, y, z), c);
        }

        @Override
        public BlockKind classify(int x, int y, int z) {
            if (unloadedChunks.contains(PlacementSearch.chunkKey(x >> 4, z >> 4))) {
                return BlockKind.UNKNOWN;
            }
            BlockKind c = blocks.get(key(x, y, z));
            if (c != null) {
                return c;
            }
            return y < groundY ? BlockKind.SOLID : BlockKind.OPEN;
        }

        void rectFrameZ(int x0, int y0, int z, int w, int h) {
            for (int x = x0 - 1; x <= x0 + w; x++) {
                put(x, y0 - 1, z, BlockKind.FRAME);
                put(x, y0 + h, z, BlockKind.FRAME);
            }
            for (int y = y0; y < y0 + h; y++) {
                put(x0 - 1, y, z, BlockKind.FRAME);
                put(x0 + w, y, z, BlockKind.FRAME);
            }
        }
    }

    @Test
    void detectsRectangularFrame() {
        FakeWorld w = new FakeWorld();
        w.rectFrameZ(10, 65, 5, 2, 3);
        Optional<FrameScan> scan = FrameScanner.scanAny(w, 10, 65, 5,
            List.of(PlaneAxis.X, PlaneAxis.Y, PlaneAxis.Z), ScanLimits.NETHER_LIKE);
        assertTrue(scan.isPresent());
        FrameScan s = scan.get();
        assertEquals(PlaneAxis.Z, s.axis());
        assertEquals(2, s.width());
        assertEquals(3, s.height());
        assertTrue(s.center().approxEquals(new Vec3D(11, 66.5, 5.5), 1.0e-12));
        assertTrue(s.surfaceShape() instanceof RectShape);
    }

    @Test
    void detectsIrregularFrameAndRejectsGaps() {
        FakeWorld w = new FakeWorld();
        int[][] open = {{0, 70}, {1, 70}, {2, 70}, {0, 71}, {0, 72}};
        Set<Long> openSet = new HashSet<>();
        for (int[] c : open) {
            openSet.add(FakeWorld.key(c[0], c[1], 0));
        }
        for (int[] c : open) {
            int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : around) {
                int x = c[0] + d[0], y = c[1] + d[1];
                if (!openSet.contains(FakeWorld.key(x, y, 0))) {
                    w.put(x, y, 0, BlockKind.FRAME);
                }
            }
        }
        Optional<FrameScan> scan = FrameScanner.scan(w, 0, 71, 0, PlaneAxis.Z, ScanLimits.NETHER_LIKE);
        assertTrue(scan.isPresent());
        assertEquals(5, scan.get().interior().count());
        assertFalse(scan.get().interior().isFullRectangle());

        w.put(3, 70, 0, BlockKind.OPEN);
        assertTrue(FrameScanner.scan(w, 0, 71, 0, PlaneAxis.Z, ScanLimits.NETHER_LIKE).isEmpty());
    }

    @Test
    void openFieldIsNotAFrame() {
        FakeWorld w = new FakeWorld();
        assertTrue(FrameScanner.scan(w, 0, 80, 0, PlaneAxis.Z, ScanLimits.NETHER_LIKE).isEmpty());
    }

    @Test
    void placementOnFlatGroundIsNatural() {
        FakeWorld w = new FakeWorld();
        FrameTemplate t = new FrameTemplate(net.night.ipreforged.core.geom.CellMask2D.filled(2, 3), PlaneAxis.Z, true);
        PlacementSearch search = new PlacementSearch(List.of(t), 100, 70, 100, PlacementSearch.Rules.defaults(0, 256));
        Placement p = search.runToCompletion(w).orElseThrow();
        assertFalse(p.forced());
        assertEquals(64, p.minB());
        assertTrue(search.probesUsed() < 2_000, "used " + search.probesUsed());
    }

    @Test
    void placementPausesForUnloadedChunks() {
        FakeWorld w = new FakeWorld();
        w.unloadedChunks.add(PlacementSearch.chunkKey(100 >> 4, 100 >> 4));
        FrameTemplate t = new FrameTemplate(net.night.ipreforged.core.geom.CellMask2D.filled(2, 3), PlaneAxis.Z, true);
        PlacementSearch search = new PlacementSearch(List.of(t), 100, 70, 100, PlacementSearch.Rules.defaults(0, 256));
        assertEquals(PlacementSearch.Status.NEEDS_CHUNKS, search.step(w, 10_000));
        assertTrue(search.pendingChunks().contains(PlacementSearch.chunkKey(6, 6)));
        w.unloadedChunks.clear();
        while (search.step(w, 10_000) == PlacementSearch.Status.RUNNING) {
        }
        assertEquals(PlacementSearch.Status.DONE, search.status());
        assertFalse(search.result().orElseThrow().forced());
    }

    @Test
    void solidWorldForcesPlacement() {
        FakeWorld w = new FakeWorld();
        w.groundY = 10_000;
        FrameTemplate t = new FrameTemplate(net.night.ipreforged.core.geom.CellMask2D.filled(2, 3), PlaneAxis.Z, true);
        PlacementSearch.Rules rules = new PlacementSearch.Rules(8, 2, 4, 0, 256, true, 2.0, 24.0);
        Placement p = new PlacementSearch(List.of(t), 0, 70, 0, rules).runToCompletion(w).orElseThrow();
        assertTrue(p.forced());
        assertFalse(p.platformCells().isEmpty());
    }

    @Test
    void frameIndexFindsNearestAndIgnoresRotation() {
        FrameIndex index = new FrameIndex();
        var mask = new net.night.ipreforged.core.geom.CellMask2D(2, 3);
        for (int y = 0; y < 3; y++) {
            mask.set(0, y, true);
        }
        mask.set(1, 0, true);
        FrameTemplate t = new FrameTemplate(mask, PlaneAxis.Z, false);
        long sig = FrameIndex.signatureOf(t);
        assertEquals(sig, FrameIndex.signatureOf(t.rotatedInPlane()));
        assertEquals(sig, FrameIndex.signatureOf(t.mirrored()));

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        index.add("nether", new FrameIndex.Entry(a, "gate", new FrameScan(PlaneAxis.Z, 0, 64, 0, mask), sig));
        index.add("nether", new FrameIndex.Entry(b, "gate", new FrameScan(PlaneAxis.Z, 300, 64, 300, mask), sig));
        assertEquals(a, index.nearest("nether", new Vec3D(10, 64, 10), 128, e -> true).orElseThrow().id());
        assertEquals(b, index.nearest("nether", new Vec3D(290, 64, 290), 128, e -> true).orElseThrow().id());
        assertTrue(index.nearest("nether", new Vec3D(1000, 64, 1000), 128, e -> true).isEmpty());
        assertTrue(index.remove(a));
        assertEquals(1, index.size());
    }
}
