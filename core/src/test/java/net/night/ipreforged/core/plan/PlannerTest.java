package net.night.ipreforged.core.plan;

import net.night.ipreforged.core.geom.RectShape;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlannerTest {

    static final class ListSource implements PortalSource {
        final List<PortalSnapshot> portals = new ArrayList<>();

        @Override
        public List<PortalSnapshot> portalsIn(String dimension, Box3D area) {
            List<PortalSnapshot> out = new ArrayList<>();
            for (PortalSnapshot p : portals) {
                if (p.dimension().equals(dimension) && p.bounds().inflate(0.01).intersects(area)) {
                    out.add(p);
                }
            }
            return out;
        }
    }

    static ListSource twoWayPair() {
        ListSource s = new ListSource();
        Frame3D frame = new Frame3D(new Vec3D(0, 65.5, 0), Vec3D.UNIT_X, Vec3D.UNIT_Y);
        PortalSnapshot p = PortalSnapshot.create(UUID.randomUUID(), "overworld", frame, RectShape.centered(2, 3),
            "nether", new Vec3D(100, 40, 100), Quat.IDENTITY, 0.125, PortalFlags.DEFAULTS);
        s.portals.add(p);
        s.portals.add(p.reverse(UUID.randomUUID()));
        return s;
    }

    @Test
    void planRendersPortalInFrontOnly() {
        ListSource src = twoWayPair();
        ViewPlanner.Plan front = ViewPlanner.plan("overworld", new Vec3D(0, 66, 5), b -> true, src,
            ViewPlanner.Settings.defaults(), p -> true);
        assertEquals(1, front.roots().size());
        ViewPlanner.Plan behind = ViewPlanner.plan("overworld", new Vec3D(0, 66, -5), b -> true, src,
            ViewPlanner.Settings.defaults(), p -> true);
        assertEquals(0, behind.roots().size());
    }

    @Test
    void planDoesNotRecurseIntoTheWindowItLooksThrough() {
        ListSource src = twoWayPair();
        ViewPlanner.Plan plan = ViewPlanner.plan("overworld", new Vec3D(0, 66, 5), b -> true, src,
            ViewPlanner.Settings.defaults(), p -> true);
        assertTrue(plan.roots().get(0).children().isEmpty());
        assertEquals(1, plan.viewCount());
    }

    @Test
    void mirrorCorridorIsBoundedByBudget() {
        ListSource s = new ListSource();
        Frame3D a = new Frame3D(new Vec3D(0, 0, 0), Vec3D.UNIT_X, Vec3D.UNIT_Y);
        Frame3D b = new Frame3D(new Vec3D(0, 0, 10), Vec3D.UNIT_X.negate(), Vec3D.UNIT_Y);
        s.portals.add(PortalSnapshot.create(UUID.randomUUID(), "w", a, RectShape.centered(4, 4), "w",
            new Vec3D(0, 0, 10), Quat.IDENTITY, 1, PortalFlags.DEFAULTS));
        s.portals.add(PortalSnapshot.create(UUID.randomUUID(), "w", b, RectShape.centered(4, 4), "w",
            new Vec3D(0, 0, 0), Quat.IDENTITY, 1, PortalFlags.DEFAULTS));
        ViewPlanner.Settings settings = new ViewPlanner.Settings(10, 6, 256, 128, 0, 0);
        ViewPlanner.Plan plan = ViewPlanner.plan("w", new Vec3D(0, 0, 5), x -> true, s, settings, p -> true);
        assertTrue(plan.viewCount() <= 6);
        assertTrue(plan.viewCount() >= 2);
    }

    @Test
    void loadPlanCoversNetherSideAndRespectsCaps() {
        ListSource src = twoWayPair();
        LoadPlanner.Settings settings = new LoadPlanner.Settings(3, 4, 2, 10_000);
        LoadPlan plan = LoadPlanner.plan(new LoadPlanner.Viewer("overworld", new Vec3D(0, 66, 8), 12), src, settings);
        assertTrue(plan.contains("nether", 100 >> 4, 100 >> 4));
        assertFalse(plan.contains("nether", (100 >> 4) + 6, 100 >> 4));
        assertFalse(plan.dimensions().contains("overworld"));
    }

    @Test
    void portalAboutToBeCrossedLoadsTheWholeArrivalArea() {
        ListSource src = new ListSource();
        Frame3D frame = new Frame3D(new Vec3D(0, 65.5, 0), Vec3D.UNIT_X, Vec3D.UNIT_Y);
        src.portals.add(PortalSnapshot.create(UUID.randomUUID(), "overworld", frame, RectShape.centered(2, 3),
            "nether", new Vec3D(100, 40, 100), Quat.IDENTITY, 1.0, PortalFlags.DEFAULTS));
        LoadPlanner.Settings settings = new LoadPlanner.Settings(1, 4, 2, 10_000, 4.0);
        int exitX = 100 >> 4;
        int exitZ = 100 >> 4;

        LoadPlan far = LoadPlanner.plan(new LoadPlanner.Viewer("overworld", new Vec3D(0, 66, 40), 12), src, settings);
        assertTrue(far.contains("nether", exitX, exitZ));
        assertFalse(far.contains("nether", exitX + 8, exitZ));

        LoadPlan near = LoadPlanner.plan(new LoadPlanner.Viewer("overworld", new Vec3D(0, 66, 2), 12), src, settings);
        assertTrue(near.contains("nether", exitX + 8, exitZ));
        assertFalse(near.contains("nether", exitX + 13, exitZ));

        assertTrue(near.nearFocus("nether", exitX + 2, exitZ - 3, 3));
        assertFalse(near.nearFocus("nether", exitX + 8, exitZ, 3));
        assertFalse(near.nearFocus("overworld", exitX, exitZ, 3));
    }

    @Test
    void trackerKeepsChunksDuringRetention() {
        LoadTracker tracker = new LoadTracker(40);
        LoadPlan a = new LoadPlan();
        a.add("nether", 1, 1, 1, 100);
        LoadTracker.Delta d1 = tracker.update(a, 0);
        assertEquals(1, d1.added().get("nether").size());
        LoadTracker.Delta d2 = tracker.update(new LoadPlan(), 10);
        assertTrue(d2.removed().isEmpty());
        LoadTracker.Delta d3 = tracker.update(new LoadPlan(), 50);
        assertEquals(1, d3.removed().get("nether").size());
    }

    @Test
    void budgetBacksOffAndRecovers() {
        FrameBudget b = new FrameBudget(1, 16, 4.0);
        b.report(20.0, 16);
        assertEquals(8, b.views());
        for (int i = 0; i < 200; i++) {
            b.report(1.0, b.views());
        }
        assertTrue(b.views() > 8);
    }
}
