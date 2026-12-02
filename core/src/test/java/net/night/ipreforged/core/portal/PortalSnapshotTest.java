package net.night.ipreforged.core.portal;

import net.night.ipreforged.core.anim.Easing;
import net.night.ipreforged.core.anim.PoseDelta;
import net.night.ipreforged.core.anim.Timeline;
import net.night.ipreforged.core.geom.RectShape;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalSnapshotTest {

    static PortalSnapshot netherPortal() {
        Frame3D frame = new Frame3D(new Vec3D(0, 65.5, 0), Vec3D.UNIT_X, Vec3D.UNIT_Y);
        return PortalSnapshot.create(UUID.randomUUID(), "minecraft:overworld", frame, RectShape.centered(2, 3),
            "minecraft:the_nether", new Vec3D(100, 40, 100), Quat.IDENTITY, 0.125, PortalFlags.DEFAULTS);
    }

    @Test
    void crossingOnlyFromFrontInsideOutline() {
        PortalSnapshot p = netherPortal();
        double t = p.crossingFraction(new Vec3D(0, 66, 1), new Vec3D(0, 66, -1), Traversal.SURFACE_TOLERANCE);
        assertEquals(0.5, t, 1.0e-12);
        assertTrue(Double.isNaN(p.crossingFraction(new Vec3D(0, 66, -1), new Vec3D(0, 66, 1), 1.0e-3)));
        assertTrue(Double.isNaN(p.crossingFraction(new Vec3D(5, 66, 1), new Vec3D(5, 66, -1), 1.0e-3)));
    }

    @Test
    void startingExactlyOnThePlaneIsNotACrossing() {
        PortalSnapshot p = netherPortal();
        assertTrue(Double.isNaN(p.crossingFraction(new Vec3D(0, 66, 0), new Vec3D(0, 66, -1), 1.0e-3)));
        assertEquals(1.0, p.crossingFraction(new Vec3D(0, 66, 0.25), new Vec3D(0, 66, 0), 1.0e-3), 1.0e-12);
    }

    @Test
    void carriedTravellerIsNotSentStraightBackThroughATwoSidedReturn() {
        PortalSnapshot p = netherPortal();
        java.util.Map<GroupRole, PortalSnapshot> group = PortalGroupLayout.layout(p, true, true);
        PortalSnapshot reverse = group.get(GroupRole.REVERSE);
        PortalSnapshot reverseBack = group.get(GroupRole.REVERSE_BACKFACE);
        Vec3D eye = new Vec3D(0.2, 66.0, 0.0);
        Traversal.Carried c = Traversal.carry(p, eye, new Vec3D(0, 0, -0.25), 180, 0);
        Vec3D arrival = c.position();
        Vec3D next = arrival.add(c.velocity().mul(12));
        assertTrue(Double.isNaN(reverse.crossingFraction(arrival, next, Traversal.SURFACE_TOLERANCE)));
        assertTrue(Double.isNaN(reverseBack.crossingFraction(arrival, next, Traversal.SURFACE_TOLERANCE)));
        Vec3D back = arrival.sub(c.velocity().mul(12));
        assertTrue(!Double.isNaN(reverse.crossingFraction(arrival, back, Traversal.SURFACE_TOLERANCE)));
    }

    @Test
    void withoutToleranceAnEyeAHairInFrontHasNotCrossedYet() {
        PortalSnapshot p = netherPortal();
        PortalSnapshot reverseBack = PortalGroupLayout.layout(p, true, true).get(GroupRole.REVERSE_BACKFACE);
        Vec3D before = new Vec3D(0.2, 66.0, 0.25);
        Vec3D hairInFront = new Vec3D(0.2, 66.0, 0.0005);
        Vec3D onward = p.warp().applyPoint(new Vec3D(0.2, 66.0, -0.25));
        assertTrue(Traversal.firstCrossing(List.of(p), before, hairInFront, x -> true).isPresent());
        assertFalse(Double.isNaN(reverseBack.crossingFraction(p.warp().applyPoint(hairInFront), onward, 0.0)));
        assertFalse(Traversal.firstCrossing(List.of(p), before, hairInFront, x -> true, 0.0).isPresent());
        Vec3D onSurface = new Vec3D(0.2, 66.0, 0.0);
        assertTrue(Traversal.firstCrossing(List.of(p), before, onSurface, x -> true, 0.0).isPresent());
        assertTrue(Double.isNaN(reverseBack.crossingFraction(p.warp().applyPoint(onSurface), onward, 0.0)));
    }

    @Test
    void reversePortalLeadsBack() {
        PortalSnapshot p = netherPortal();
        PortalSnapshot r = p.reverse(UUID.randomUUID());
        assertEquals("minecraft:the_nether", r.dimension());
        assertEquals("minecraft:overworld", r.targetDimension());
        assertTrue(r.frame().origin().approxEquals(new Vec3D(100, 40, 100), 1.0e-9));
        assertEquals(0.25 * 0.375, r.shape().area(), 1.0e-12);
        Vec3D start = new Vec3D(0.3, 66, 0.2);
        Vec3D there = p.warp().applyPoint(start);
        assertTrue(start.approxEquals(r.warp().applyPoint(there), 1.0e-9));
        Vec3D exitedAndStepped = p.warp().applyPoint(new Vec3D(0, 66, -0.5));
        assertTrue(r.isInFront(exitedAndStepped));
    }

    @Test
    void flippedPortalSharesSurface() {
        PortalSnapshot p = netherPortal();
        PortalSnapshot f = p.flipped(UUID.randomUUID());
        assertTrue(f.isInFront(new Vec3D(0, 66, -1)));
        assertFalse(f.isInFront(new Vec3D(0, 66, 1)));
        double t = f.crossingFraction(new Vec3D(0.9, 66, -1), new Vec3D(0.9, 66, 1), 1.0e-3);
        assertEquals(0.5, t, 1.0e-12);
    }

    @Test
    void traversalPicksEarliestPortal() {
        PortalSnapshot near = netherPortal();
        Frame3D farFrame = new Frame3D(new Vec3D(0, 65.5, -2), Vec3D.UNIT_X, Vec3D.UNIT_Y);
        PortalSnapshot far = PortalSnapshot.create(UUID.randomUUID(), "minecraft:overworld", farFrame,
            RectShape.centered(2, 3), "minecraft:the_end", Vec3D.ZERO, Quat.IDENTITY, 1, PortalFlags.DEFAULTS);
        Optional<Traversal.Crossing> c = Traversal.firstCrossing(List.of(far, near),
            new Vec3D(0, 66, 1), new Vec3D(0, 66, -3), x -> true);
        assertTrue(c.isPresent());
        assertEquals(near.id(), c.get().portal().id());
    }

    @Test
    void carryRotatesLookAndVelocity() {
        Frame3D frame = new Frame3D(Vec3D.ZERO, Vec3D.UNIT_X, Vec3D.UNIT_Y);
        PortalSnapshot p = PortalSnapshot.create(UUID.randomUUID(), "a", frame, RectShape.centered(2, 2), "b",
            new Vec3D(50, 0, 0), Quat.axisAngleDegrees(Vec3D.UNIT_Y, 90), 1, PortalFlags.DEFAULTS);
        Traversal.Carried c = Traversal.carry(p, new Vec3D(0, 0, 0.1), new Vec3D(0, 0, -0.3), 180, 0);
        assertEquals(90, c.yaw(), 1.0e-9);
        assertTrue(c.velocity().approxEquals(new Vec3D(-0.3, 0, 0), 1.0e-12));
    }

    @Test
    void straddlingBoxSplits() {
        PortalSnapshot p = netherPortal();
        Box3D box = new Box3D(-0.3, 65, -0.4, 0.3, 66.8, 0.2);
        Traversal.Split s = Traversal.split(p, box);
        assertNotNull(s);
        assertEquals(0, s.nearSide().minZ(), 1.0e-12);
        assertNotNull(s.farSide());
        assertTrue(s.farSide().sizeZ() < 0.06);
    }

    @Test
    void poseDeltaMovesEntryButKeepsExit() {
        PortalSnapshot p = netherPortal();
        PortalSnapshot moved = PoseDelta.entryMove(new Vec3D(3, 0, 0)).applyTo(p);
        assertTrue(moved.frame().origin().approxEquals(new Vec3D(3, 65.5, 0), 1.0e-12));
        assertTrue(moved.exitOrigin().approxEquals(p.exitOrigin(), 1.0e-9));
    }

    @Test
    void timelinePlaysAndLoops() {
        Timeline t = Timeline.builder()
            .then(10, PoseDelta.resize(2, 2), Easing.LINEAR)
            .playback(Timeline.Playback.PING_PONG)
            .build();
        assertEquals(1.0, t.sample(0).sizeU(), 1.0e-12);
        assertEquals(1.5, t.sample(5).sizeU(), 1.0e-12);
        assertEquals(2.0, t.sample(10).sizeU(), 1.0e-12);
        assertEquals(1.5, t.sample(15).sizeU(), 1.0e-12);
    }
}
