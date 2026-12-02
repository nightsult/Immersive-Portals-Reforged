package net.night.ipreforged.core.portal;

import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Mat3D;
import net.night.ipreforged.core.math.Plane3D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.math.Warp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class PortalSnapshot {

    private final UUID id;
    private final String dimension;
    private final Frame3D frame;
    private final Shape2D shape;
    private final String targetDimension;
    private final Warp warp;
    private final int flags;

    private final Plane3D plane;
    private final Box3D bounds;

    private PortalSnapshot(UUID id, String dimension, Frame3D frame, Shape2D shape,
                           String targetDimension, Warp warp, int flags) {
        this.id = Objects.requireNonNull(id, "id");
        this.dimension = Objects.requireNonNull(dimension, "dimension");
        this.frame = Objects.requireNonNull(frame, "frame");
        this.shape = Objects.requireNonNull(shape, "shape");
        this.targetDimension = Objects.requireNonNull(targetDimension, "targetDimension");
        this.warp = Objects.requireNonNull(warp, "warp");
        this.flags = flags;
        this.plane = frame.plane();
        this.bounds = computeBounds(frame, shape.bounds());
    }

    public static PortalSnapshot create(UUID id, String dimension, Frame3D frame, Shape2D shape,
                                        String targetDimension, Vec3D exitOrigin, Quat rotation,
                                        double scale, int flags) {
        boolean mirror = PortalFlags.has(flags, PortalFlags.MIRROR);
        Warp warp = Warp.between(frame.origin(), exitOrigin, rotation, scale, mirror ? frame.normal() : null);
        return new PortalSnapshot(id, dimension, frame, shape, targetDimension, warp, flags);
    }

    public static PortalSnapshot withWarp(UUID id, String dimension, Frame3D frame, Shape2D shape,
                                          String targetDimension, Warp warp, int flags) {
        return new PortalSnapshot(id, dimension, frame, shape, targetDimension, warp, flags);
    }

    private static Box3D computeBounds(Frame3D frame, Rect2D r) {
        List<Vec3D> corners = new ArrayList<>(4);
        corners.add(frame.toWorld(r.minU(), r.minV(), 0));
        corners.add(frame.toWorld(r.maxU(), r.minV(), 0));
        corners.add(frame.toWorld(r.maxU(), r.maxV(), 0));
        corners.add(frame.toWorld(r.minU(), r.maxV(), 0));
        return Box3D.enclosing(corners);
    }

    public UUID id() {
        return id;
    }

    public String dimension() {
        return dimension;
    }

    public Frame3D frame() {
        return frame;
    }

    public Shape2D shape() {
        return shape;
    }

    public String targetDimension() {
        return targetDimension;
    }

    public Warp warp() {
        return warp;
    }

    public int flags() {
        return flags;
    }

    public boolean hasFlag(int flag) {
        return PortalFlags.has(flags, flag);
    }

    public Plane3D plane() {
        return plane;
    }

    public Box3D bounds() {
        return bounds;
    }

    public Box3D exitBounds() {
        return warp.applyBox(bounds);
    }

    public Vec3D exitOrigin() {
        return warp.applyPoint(frame.origin());
    }

    public boolean isInFront(Vec3D p) {
        return plane.signedDistance(p) > 0;
    }

    public boolean projectsInside(Vec3D p) {
        Vec3D l = frame.toLocal(p);
        return shape.contains(l.x(), l.y());
    }

    public double crossingFraction(Vec3D from, Vec3D to, double tolerance) {
        double d0 = plane.signedDistance(from);
        double d1 = plane.signedDistance(to);
        if (!(d0 > 0) || d1 > tolerance || d0 <= d1) {
            return Double.NaN;
        }
        double t = d1 >= 0 ? 1.0 : d0 / (d0 - d1);
        Vec3D hit = from.lerp(to, t);
        Vec3D l = frame.toLocal(hit);
        return shape.contains(l.x(), l.y()) ? t : Double.NaN;
    }

    public double distanceTo(Vec3D p) {
        Vec3D l = frame.toLocal(p);
        Rect2D r = shape.bounds();
        double du = l.x() < r.minU() ? r.minU() - l.x() : (l.x() > r.maxU() ? l.x() - r.maxU() : 0);
        double dv = l.y() < r.minV() ? r.minV() - l.y() : (l.y() > r.maxV() ? l.y() - r.maxV() : 0);
        return Math.sqrt(du * du + dv * dv + l.z() * l.z());
    }

    public PortalSnapshot reverse(UUID reverseId) {
        Frame3D exitFrame = warp.applyFrame(frame).reversed();
        double s = warp.scale();
        Shape2D exitShape = shape.scaled(-s, s);
        return new PortalSnapshot(reverseId, targetDimension, exitFrame, exitShape, dimension, warp.inverse(), flags);
    }

    public PortalSnapshot flipped(UUID flippedId) {
        Frame3D back = frame.reversed();
        Shape2D backShape = shape.scaled(-1, 1);
        return new PortalSnapshot(flippedId, dimension, back, backShape, targetDimension, warp, flags);
    }

    public PortalSnapshot withShape(Shape2D newShape) {
        return new PortalSnapshot(id, dimension, frame, newShape, targetDimension, warp, flags);
    }

    public PortalSnapshot withWarp(Warp newWarp) {
        return new PortalSnapshot(id, dimension, frame, shape, targetDimension, newWarp, flags);
    }

    public PortalSnapshot withFlags(int newFlags) {
        if (PortalFlags.has(newFlags, PortalFlags.MIRROR) != PortalFlags.has(flags, PortalFlags.MIRROR)) {
            throw new IllegalArgumentException("mirror flag changes the warp; rebuild the snapshot instead");
        }
        return new PortalSnapshot(id, dimension, frame, shape, targetDimension, warp, newFlags);
    }

    public PortalSnapshot withFrame(Frame3D newFrame) {
        Mat3D oldAxes = Mat3D.ofColumns(frame.axisU(), frame.axisV(), frame.normal());
        Mat3D newAxes = Mat3D.ofColumns(newFrame.axisU(), newFrame.axisV(), newFrame.normal());
        Mat3D relative = oldAxes.mul(newAxes.transpose());
        Warp newToOld = Warp.ofMatrix(relative, frame.origin().sub(relative.transform(newFrame.origin())));
        return new PortalSnapshot(id, dimension, newFrame, shape, targetDimension, newToOld.then(warp), flags);
    }

    @Override
    public String toString() {
        return "PortalSnapshot{" + id + " " + dimension + " → " + targetDimension + " @ " + frame.origin() + "}";
    }
}
