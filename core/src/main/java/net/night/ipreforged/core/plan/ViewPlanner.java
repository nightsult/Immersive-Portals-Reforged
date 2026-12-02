package net.night.ipreforged.core.plan;

import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public final class ViewPlanner {

    public enum Quality {
        FULL,
        REDUCED,
        DEFERRED
    }

    public record Settings(int maxDepth, int maxViews, double maxDistance, double nestedDistance,
                           double reducedBelow, double deferBelow) {
        public static Settings defaults() {
            return new Settings(5, 24, 256, 128, 0.02, 0.0015);
        }
    }

    public static final class Node {
        private final PortalSnapshot portal;
        private final int depth;
        private final Vec3D eyeInTarget;
        private final ViewCone cone;
        private final double priority;
        private Quality quality;
        private final List<Node> children = new ArrayList<>();
        private final Node parent;

        Node(PortalSnapshot portal, int depth, Vec3D eyeInTarget, ViewCone cone, double priority, Node parent) {
            this.portal = portal;
            this.depth = depth;
            this.eyeInTarget = eyeInTarget;
            this.cone = cone;
            this.priority = priority;
            this.parent = parent;
        }

        public PortalSnapshot portal() {
            return portal;
        }

        public int depth() {
            return depth;
        }

        public Vec3D eyeInTarget() {
            return eyeInTarget;
        }

        public ViewCone cone() {
            return cone;
        }

        public double priority() {
            return priority;
        }

        public Quality quality() {
            return quality;
        }

        public List<Node> children() {
            return children;
        }

        public Node parent() {
            return parent;
        }
    }

    public record Plan(List<Node> roots, int viewCount, int culledCount) {
        public static final Plan EMPTY = new Plan(List.of(), 0, 0);
    }

    private ViewPlanner() {
    }

    public static Plan plan(String dimension, Vec3D eye, Predicate<Box3D> frustumTest, PortalSource source,
                            Settings settings, Predicate<PortalSnapshot> filter) {
        if (settings.maxDepth() <= 0 || settings.maxViews() <= 0) {
            return Plan.EMPTY;
        }
        List<Node> roots = new ArrayList<>();
        int[] culled = {0};
        int views = 0;

        ArrayDeque<Node> frontier = new ArrayDeque<>();
        List<Node> level = candidates(dimension, eye, ViewCone.UNBOUNDED, frustumTest, source,
            settings.maxDistance(), 1, null, filter, culled);
        level.sort(Comparator.comparingDouble(Node::priority).reversed());
        for (Node n : level) {
            if (views >= settings.maxViews()) {
                culled[0]++;
                continue;
            }
            n.quality = qualityFor(n, settings);
            roots.add(n);
            frontier.add(n);
            views++;
        }

        while (!frontier.isEmpty() && views < settings.maxViews()) {
            Node parent = frontier.poll();
            if (parent.depth >= settings.maxDepth() || parent.quality == Quality.DEFERRED) {
                continue;
            }
            List<Node> kids = candidates(parent.portal.targetDimension(), parent.eyeInTarget, parent.cone,
                box -> true, source, settings.nestedDistance(), parent.depth + 1, parent, filter, culled);
            kids.sort(Comparator.comparingDouble(Node::priority).reversed());
            for (Node k : kids) {
                if (views >= settings.maxViews()) {
                    culled[0]++;
                    continue;
                }
                k.quality = qualityFor(k, settings);
                parent.children.add(k);
                frontier.add(k);
                views++;
            }
        }
        return new Plan(List.copyOf(roots), views, culled[0]);
    }

    private static List<Node> candidates(String dimension, Vec3D eye, ViewCone cone, Predicate<Box3D> frustum,
                                         PortalSource source, double reach, int depth, Node parent,
                                         Predicate<PortalSnapshot> filter, int[] culled) {
        Box3D area = Box3D.around(eye, reach, reach, reach);
        List<Node> out = new ArrayList<>();
        for (PortalSnapshot p : source.portalsIn(dimension, area)) {
            if (!p.hasFlag(PortalFlags.VISIBLE) || !filter.test(p)) {
                continue;
            }
            if (parent != null && isBackOf(p, parent.portal)) {
                continue;
            }
            if (!p.isInFront(eye)) {
                continue;
            }
            Box3D b = p.bounds();
            if (!frustum.test(b) || !cone.mayContain(b)) {
                culled[0]++;
                continue;
            }
            double dist = Math.max(0.25, p.distanceTo(eye));
            if (dist > reach) {
                continue;
            }
            ViewCone own = ViewCone.through(p, eye);
            if (own == null) {
                continue;
            }
            ViewCone nested = cone == ViewCone.UNBOUNDED ? own : cone.mapped(p).and(own);
            double priority = solidAngle(p, eye, dist) / depth;
            out.add(new Node(p, depth, p.warp().applyPoint(eye), nested, priority, parent));
        }
        return out;
    }

    private static boolean isBackOf(PortalSnapshot p, PortalSnapshot parent) {
        if (!p.dimension().equals(parent.targetDimension())) {
            return false;
        }
        Vec3D exit = parent.exitOrigin();
        if (p.frame().origin().distanceSquaredTo(exit) > 1.0e-4) {
            return false;
        }
        Vec3D exitNormal = parent.warp().applyDirection(parent.frame().normal());
        return p.frame().normal().dot(exitNormal) < -0.99;
    }

    static double solidAngle(PortalSnapshot p, Vec3D eye, double dist) {
        Vec3D toEye = eye.sub(p.frame().origin());
        double cos = Math.abs(toEye.normalized().dot(p.frame().normal()));
        return Math.min(2 * Math.PI, p.shape().area() * Math.max(0.05, cos) / (dist * dist));
    }

    private static Quality qualityFor(Node n, Settings s) {
        if (n.priority < s.deferBelow()) {
            return Quality.DEFERRED;
        }
        if (n.priority < s.reducedBelow() || n.depth > 2) {
            return Quality.REDUCED;
        }
        return Quality.FULL;
    }
}
