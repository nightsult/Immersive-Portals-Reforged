package net.night.ipreforged.core.plan;

import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Plane3D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.ArrayList;
import java.util.List;

public final class ViewCone {

    public static final ViewCone UNBOUNDED = new ViewCone(List.of());

    private final List<Plane3D> planes;

    private ViewCone(List<Plane3D> planes) {
        this.planes = planes;
    }

    public List<Plane3D> planes() {
        return planes;
    }

    public static ViewCone through(PortalSnapshot portal, Vec3D eye) {
        if (!portal.isInFront(eye)) {
            return null;
        }
        Frame3D f = portal.frame();
        Rect2D r = portal.shape().bounds();
        Vec3D[] corners = {
            f.toWorld(r.minU(), r.minV(), 0),
            f.toWorld(r.maxU(), r.minV(), 0),
            f.toWorld(r.maxU(), r.maxV(), 0),
            f.toWorld(r.minU(), r.maxV(), 0)
        };
        Vec3D center = f.toWorld(r.centerU(), r.centerV(), 0);
        List<Plane3D> planes = new ArrayList<>(5);
        planes.add(portal.plane().flipped());
        for (int i = 0; i < 4; i++) {
            Vec3D a = corners[i];
            Vec3D b = corners[(i + 1) % 4];
            Vec3D n = a.sub(eye).cross(b.sub(eye)).normalized();
            if (n == Vec3D.ZERO) {
                continue;
            }
            Plane3D p = new Plane3D(eye, n);
            Vec3D probe = center.addScaled(f.normal(), -1.0);
            if (p.signedDistance(probe) < 0) {
                p = p.flipped();
            }
            planes.add(p);
        }
        List<Plane3D> mapped = new ArrayList<>(planes.size());
        for (Plane3D p : planes) {
            mapped.add(portal.warp().applyPlane(p));
        }
        return new ViewCone(List.copyOf(mapped));
    }

    public boolean mayContain(Box3D box) {
        for (Plane3D p : planes) {
            if (box.sideOf(p) == Box3D.PlaneSide.BACK) {
                return false;
            }
        }
        return true;
    }

    public boolean contains(Vec3D point) {
        for (Plane3D p : planes) {
            if (p.signedDistance(point) < 0) {
                return false;
            }
        }
        return true;
    }

    public ViewCone and(ViewCone other) {
        if (planes.isEmpty()) {
            return other;
        }
        if (other.planes.isEmpty()) {
            return this;
        }
        List<Plane3D> all = new ArrayList<>(planes);
        all.addAll(other.planes);
        return new ViewCone(List.copyOf(all));
    }

    public ViewCone mapped(PortalSnapshot portal) {
        List<Plane3D> mapped = new ArrayList<>(planes.size());
        for (Plane3D p : planes) {
            mapped.add(portal.warp().applyPlane(p));
        }
        return new ViewCone(List.copyOf(mapped));
    }
}
