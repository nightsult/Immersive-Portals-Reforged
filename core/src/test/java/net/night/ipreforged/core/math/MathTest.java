package net.night.ipreforged.core.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathTest {

    private static final double EPS = 1.0e-9;

    private static void assertVec(Vec3D expected, Vec3D actual) {
        assertTrue(expected.approxEquals(actual, 1.0e-7), () -> "expected " + expected + " got " + actual);
    }

    @Test
    void quaternionRotatesAroundAxis() {
        Quat q = Quat.axisAngleDegrees(Vec3D.UNIT_Y, 90);
        assertVec(new Vec3D(0, 0, -1), q.rotate(Vec3D.UNIT_X));
        assertVec(Vec3D.UNIT_Y, q.rotate(Vec3D.UNIT_Y));
    }

    @Test
    void quaternionMatrixRoundTrip() {
        Quat q = Quat.axisAngle(new Vec3D(1, 2, 3), 1.234);
        Quat back = Quat.fromMatrix(q.toMatrix());
        assertTrue(q.sameRotation(back, 1.0e-9));
        Vec3D v = new Vec3D(0.3, -2, 5);
        assertVec(q.rotate(v), q.toMatrix().transform(v));
    }

    @Test
    void quaternionCompositionOrder() {
        Quat a = Quat.axisAngleDegrees(Vec3D.UNIT_X, 30);
        Quat b = Quat.axisAngleDegrees(Vec3D.UNIT_Z, 70);
        Vec3D v = new Vec3D(1, 2, 3);
        assertVec(a.rotate(b.rotate(v)), a.mul(b).rotate(v));
    }

    @Test
    void shortestArcBetweenDirections() {
        Vec3D from = new Vec3D(1, 0, 0);
        Vec3D to = new Vec3D(0, 1, 1).normalized();
        assertVec(to, Quat.between(from, to).rotate(from));
        assertVec(from.negate(), Quat.between(from, from.negate()).rotate(from));
    }

    @Test
    void slerpEndpointsAndMidpoint() {
        Quat a = Quat.IDENTITY;
        Quat b = Quat.axisAngleDegrees(Vec3D.UNIT_Y, 90);
        assertTrue(Quat.slerp(a, b, 0).sameRotation(a, EPS));
        assertTrue(Quat.slerp(a, b, 1).sameRotation(b, EPS));
        assertEquals(Math.toRadians(45), Quat.slerp(a, b, 0.5).angle(), 1.0e-9);
    }

    @Test
    void identityAngleIsZeroEvenWhenNegated() {
        assertEquals(0, Quat.IDENTITY.negate().angle(), EPS);
    }

    @Test
    void warpInverseAndComposition() {
        Warp w = Warp.between(new Vec3D(10, 64, 10), new Vec3D(1, 70, -3),
            Quat.axisAngleDegrees(new Vec3D(0, 1, 0.2), 37), 0.125, null);
        Vec3D p = new Vec3D(12, 65, 9);
        assertVec(p, w.inverse().applyPoint(w.applyPoint(p)));
        assertTrue(w.then(w.inverse()).isIdentity(1.0e-9));
        assertEquals(0.125, w.scale(), EPS);
        assertFalse(w.mirrored());
    }

    @Test
    void warpMapsEntryOriginToExit() {
        Vec3D entry = new Vec3D(5, 5, 5);
        Vec3D exit = new Vec3D(-100, 20, 300);
        Warp w = Warp.between(entry, exit, Quat.axisAngleDegrees(Vec3D.UNIT_Z, 180), 8, null);
        assertVec(exit, w.applyPoint(entry));
        assertVec(new Vec3D(-8, 0, 0), w.applyVector(new Vec3D(1, 0, 0)));
        assertVec(new Vec3D(-1, 0, 0), w.applyDirection(new Vec3D(1, 0, 0)));
    }

    @Test
    void mirrorWarpReflects() {
        Warp m = Warp.between(Vec3D.ZERO, Vec3D.ZERO, Quat.IDENTITY, 1, Vec3D.UNIT_Z);
        assertTrue(m.mirrored());
        assertVec(new Vec3D(1, 2, -3), m.applyPoint(new Vec3D(1, 2, 3)));
        assertTrue(m.then(m).isIdentity(1.0e-12));
    }

    @Test
    void warpedBoxContainsWarpedCorners() {
        Warp w = Warp.between(new Vec3D(1, 2, 3), new Vec3D(-4, 0, 8),
            Quat.axisAngleDegrees(new Vec3D(1, 1, 0), 33), 2.5, null);
        Box3D box = new Box3D(0, 0, 0, 1, 2, 3);
        Box3D mapped = w.applyBox(box);
        for (int i = 0; i < 8; i++) {
            Vec3D c = w.applyPoint(box.corner(i));
            assertTrue(mapped.inflate(1.0e-9).contains(c), "corner " + i);
        }
    }

    @Test
    void boxClipByPlane() {
        Box3D box = new Box3D(-1, -1, -1, 1, 1, 1);
        Plane3D plane = new Plane3D(Vec3D.ZERO, Vec3D.UNIT_X);
        Box3D front = box.clipToFront(plane);
        assertEquals(0, front.minX(), EPS);
        assertEquals(1, front.maxX(), EPS);
        assertEquals(-1, front.minY(), EPS);
        assertEquals(null, new Box3D(-3, 0, 0, -2, 1, 1).clipToFront(plane));
    }

    @Test
    void frameLocalWorldRoundTrip() {
        Frame3D f = Frame3D.orthonormal(new Vec3D(3, 4, 5), new Vec3D(1, 0, 1), new Vec3D(0, 1, 0));
        Vec3D p = new Vec3D(7, -2, 1);
        Vec3D l = f.toLocal(p);
        assertVec(p, f.toWorld(l.x(), l.y(), l.z()));
        Frame3D fromQuat = Frame3D.fromOrientation(f.origin(), f.orientation());
        assertTrue(f.approxEquals(fromQuat, 1.0e-9));
    }

    @Test
    void lookAnglesMatchGameConvention() {
        assertVec(new Vec3D(0, 0, 1), LookAngles.direction(0, 0));
        assertVec(new Vec3D(-1, 0, 0), LookAngles.direction(90, 0));
        assertVec(new Vec3D(0, -1, 0), LookAngles.direction(0, 90));
        assertEquals(90, LookAngles.yawOf(new Vec3D(-1, 0, 0), 0), 1.0e-9);
        assertEquals(-45, LookAngles.pitchOf(new Vec3D(0, 1, 1)), 1.0e-9);
    }
}
