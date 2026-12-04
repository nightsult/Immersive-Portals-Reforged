package net.night.ipreforged.core.plan;

import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LoadPlanner {

    public record Settings(int maxDepth, int directRadiusCap, int indirectRadiusCap, int maxChunks, double nearDistanceBlocks) {

        public Settings(int maxDepth, int directRadiusCap, int indirectRadiusCap, int maxChunks) {
            this(maxDepth, directRadiusCap, indirectRadiusCap, maxChunks, 0.0);
        }

        public static Settings defaults() {
            return new Settings(3, 32, 8, 4096);
        }
    }

    public record Viewer(String dimension, Vec3D position, int viewDistanceChunks) {
    }

    private record Step(String dimension, Vec3D position, double reachBlocks, int depth) {
    }

    private LoadPlanner() {
    }

    public static LoadPlan plan(Viewer viewer, PortalSource source, Settings settings) {
        LoadPlan plan = new LoadPlan();
        ArrayDeque<Step> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(new Step(viewer.dimension(), viewer.position(), viewer.viewDistanceChunks() * 16.0, 0));

        while (!queue.isEmpty()) {
            Step step = queue.poll();
            if (step.depth >= settings.maxDepth()) {
                continue;
            }
            Box3D area = Box3D.around(step.position, step.reachBlocks, step.reachBlocks, step.reachBlocks);
            List<PortalSnapshot> portals = new ArrayList<>(source.portalsIn(step.dimension, area));
            portals.sort(Comparator.comparingDouble(p -> p.distanceTo(step.position)));
            for (PortalSnapshot p : portals) {
                if (!(p.hasFlag(PortalFlags.VISIBLE) || p.hasFlag(PortalFlags.TELEPORTABLE))) {
                    continue;
                }
                double dist = p.distanceTo(step.position);
                double remaining = step.reachBlocks - dist;
                if (remaining <= 0) {
                    continue;
                }
                if (!p.isInFront(step.position)) {
                    continue;
                }
                if (!visited.add(p.id() + "@" + step.depth)) {
                    continue;
                }
                int capChunks = step.depth == 0 ? settings.directRadiusCap() : settings.indirectRadiusCap();
                if (step.depth == 0 && dist <= settings.nearDistanceBlocks()) {
                    capChunks = Math.max(capChunks, viewer.viewDistanceChunks());
                }
                double cap = capChunks * 16.0;
                double reach = Math.min(cap, remaining * p.warp().scale());
                Vec3D virtualViewer = p.warp().applyPoint(step.position);
                Vec3D focus = closestExitPoint(p, virtualViewer);
                int radiusChunks = Math.max(1, (int) Math.ceil(reach / 16.0));
                plan.addDisc(p.targetDimension(), focus.x(), focus.z(), radiusChunks, step.depth + 1, settings.maxChunks());
                if (plan.size() >= settings.maxChunks()) {
                    return plan;
                }
                queue.add(new Step(p.targetDimension(), virtualViewer, reach, step.depth + 1));
            }
        }
        return plan;
    }

    static Vec3D closestExitPoint(PortalSnapshot p, Vec3D point) {
        Frame3D exit = p.warp().applyFrame(p.frame());
        double s = p.warp().scale();
        Rect2D r = p.shape().bounds();
        Vec3D local = exit.toLocal(point);
        double u = clamp(local.x(), r.minU() * s, r.maxU() * s);
        double v = clamp(local.y(), r.minV() * s, r.maxV() * s);
        return exit.toWorld(u, v, 0);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
