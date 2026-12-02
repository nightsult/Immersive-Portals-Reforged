package net.night.ipreforged.core.portal;

import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.LookAngles;
import net.night.ipreforged.core.math.Vec3D;

import java.util.Optional;
import java.util.function.Predicate;

public final class Traversal {

    public static final double SURFACE_TOLERANCE = 1.0e-3;

    public static final double MAX_SPEED = 15.0;

    private Traversal() {
    }

    public record Crossing(PortalSnapshot portal, double fraction) {
    }

    public record Carried(Vec3D position, Vec3D velocity, double yaw, double pitch, double scale) {
    }

    public static Optional<Crossing> firstCrossing(Iterable<PortalSnapshot> portals, Vec3D from, Vec3D to,
                                                   Predicate<PortalSnapshot> canUse) {
        return firstCrossing(portals, from, to, canUse, SURFACE_TOLERANCE);
    }

    public static Optional<Crossing> firstCrossing(Iterable<PortalSnapshot> portals, Vec3D from, Vec3D to,
                                                   Predicate<PortalSnapshot> canUse, double tolerance) {
        Crossing best = null;
        for (PortalSnapshot p : portals) {
            if (!p.hasFlag(PortalFlags.TELEPORTABLE) || !canUse.test(p)) {
                continue;
            }
            double t = p.crossingFraction(from, to, tolerance);
            if (!Double.isNaN(t) && (best == null || t < best.fraction())) {
                best = new Crossing(p, t);
            }
        }
        return Optional.ofNullable(best);
    }

    public static final double EXIT_CLEARANCE = 0.01;

    public static Carried carry(PortalSnapshot p, Vec3D position, Vec3D velocity, double yawDeg, double pitchDeg) {
        Vec3D pos = p.warp().applyPoint(position);
        Vec3D exitNormal = p.warp().applyDirection(p.frame().normal()).normalized();
        double side = pos.sub(p.exitOrigin()).dot(exitNormal);
        if (side > -EXIT_CLEARANCE) {
            pos = pos.addScaled(exitNormal, -EXIT_CLEARANCE - side);
        }
        Vec3D vel = p.warp().applyVector(velocity);
        double speed = vel.length();
        if (speed > MAX_SPEED) {
            vel = vel.mul(MAX_SPEED / speed);
        }
        double[] look = LookAngles.throughWarp(p.warp(), yawDeg, pitchDeg);
        return new Carried(pos, vel, look[0], look[1], p.warp().scale());
    }

    public record Split(Box3D nearSide, Box3D farSide) {
    }

    public static Split split(PortalSnapshot p, Box3D box) {
        if (!p.hasFlag(PortalFlags.CROSS_COLLISION)) {
            return null;
        }
        Box3D.PlaneSide side = box.sideOf(p.plane());
        if (side != Box3D.PlaneSide.STRADDLING) {
            return null;
        }
        if (!p.shape().overlaps(footprint(p, box))) {
            return null;
        }
        Box3D near = box.clipToFront(p.plane());
        Box3D behind = box.clipToFront(p.plane().flipped());
        Box3D far = behind == null ? null : p.warp().applyBox(behind);
        return new Split(near, far);
    }

    static Rect2D footprint(PortalSnapshot p, Box3D box) {
        double minU = Double.POSITIVE_INFINITY, minV = Double.POSITIVE_INFINITY;
        double maxU = Double.NEGATIVE_INFINITY, maxV = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 8; i++) {
            Vec3D l = p.frame().toLocal(box.corner(i));
            minU = Math.min(minU, l.x());
            maxU = Math.max(maxU, l.x());
            minV = Math.min(minV, l.y());
            maxV = Math.max(maxV, l.y());
        }
        return new Rect2D(minU, minV, maxU, maxV);
    }
}
