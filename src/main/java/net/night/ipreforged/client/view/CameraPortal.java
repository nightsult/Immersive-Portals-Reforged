package net.night.ipreforged.client.view;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.client.LevelScope;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.UUID;
import java.util.function.Function;

/**
 * With the camera away from the player, a portal can stand between the two. The camera is then on the portal's other
 * side: the screen shows that side, and the player's own level only through the opening.
 */
public final class CameraPortal {

    /** Kept in front of the opening, so that a player half way through is not cut in two. The frame is no thinner. */
    private static final double KEPT_IN_FRONT = 0.4;
    private static final double WALL_GAP = 0.1;

    private static PortalSnapshot current;
    private static final Matrix4f PROJECTION = new Matrix4f();

    private CameraPortal() {
    }

    /** Called when the main level is about to be drawn: the portal between the player and the camera, or null. */
    static PortalSnapshot begin(Camera camera, Matrix4f projection) {
        current = between(camera);
        PROJECTION.set(projection);
        return current;
    }

    static PortalSnapshot current() {
        return current;
    }

    /** The projection of the main level before {@link #clipped} changed it. */
    static Matrix4f projection() {
        return new Matrix4f(PROJECTION);
    }

    public static PortalSnapshot between(Camera camera) {
        Entity viewer = viewer(camera);
        if (viewer == null || !camera.isDetached() || !(viewer.level() instanceof ClientLevel level)
            || RenderViews.isRenderingPortalView() || LevelScope.active() || RendererCompat.viewsOff()) {
            return null;
        }
        PortalSnapshot portal = first(level, Convert.vec(viewer.getEyePosition(partialTick())), Convert.vec(position(camera)));
        return portal != null && open(portal) != null ? portal : null;
    }

    /** What the player's level shows must start at the portal: whatever is nearer to the camera is not really there. */
    static Matrix4f clipped(PortalSnapshot portal, Camera camera, Matrix4f view, Matrix4f projection) {
        Vec3D normal = portal.plane().normal();
        double distance = -portal.plane().signedDistance(Convert.vec(position(camera)));
        double from = distance - Math.min(KEPT_IN_FRONT, distance - NearPortalView.NEAR);
        if (distance <= NearPortalView.NEAR) {
            return new Matrix4f(projection);
        }
        Vector4f plane = new Vector4f((float) normal.x(), (float) normal.y(), (float) normal.z(), (float) -from);
        return PortalRenderer.oblique(new Matrix4f(projection), inView(view, plane));
    }

    /** A plane given relative to the camera's position, as the view matrix sees it. */
    static Vector4f inView(Matrix4f view, Vector4f plane) {
        return new Matrix4f(view).invert().transpose().transform(new Vector4f(plane));
    }

    /** How far the camera can move back: through a portal it goes on in the level behind it. */
    public static BlockHitResult clip(Camera camera, ClipContext ray, Function<ClipContext, BlockHitResult> own) {
        Entity viewer = viewer(camera);
        if (viewer == null || !(viewer.level() instanceof ClientLevel level) || RenderViews.isRenderingPortalView()
            || LevelScope.active() || RendererCompat.viewsOff()) {
            return own.apply(ray);
        }
        Vec3D pivot = Convert.vec(position(camera));
        Vec3D from = Convert.vec(ray.getFrom());
        Vec3D to = Convert.vec(ray.getTo());
        PortalSnapshot portal = first(level, pivot, pivot.add(to.sub(from)));
        if (portal == null) {
            return own.apply(ray);
        }
        double start = portal.plane().signedDistance(from);
        double end = portal.plane().signedDistance(to);
        if (end >= 0.0) {
            return own.apply(ray);
        }
        double at = start <= 0.0 ? 0.0 : start / (start - end);
        Vec3 opening = Convert.vec(from.lerp(to, at));
        if (at > 0.0) {
            BlockHitResult before = own.apply(context(ray.getFrom(), opening, viewer));
            if (before.getType() != HitResult.Type.MISS) {
                return before;
            }
        }
        ClientLevel beyond = open(portal);
        if (beyond == null) {
            double gap = WALL_GAP / Math.max(WALL_GAP, from.sub(to).length());
            Vec3 wall = Convert.vec(from.lerp(to, Math.max(0.0, at - gap)));
            return new BlockHitResult(wall, Direction.UP, BlockPos.containing(wall), false);
        }
        BlockHitResult hit = beyond.clip(context(Convert.vec(portal.warp().applyPoint(Convert.vec(opening))),
            Convert.vec(portal.warp().applyPoint(to)), viewer));
        if (hit.getType() == HitResult.Type.MISS) {
            return BlockHitResult.miss(ray.getTo(), hit.getDirection(), hit.getBlockPos());
        }
        return new BlockHitResult(Convert.vec(portal.warp().inverse().applyPoint(Convert.vec(hit.getLocation()))),
            hit.getDirection(), hit.getBlockPos(), hit.isInside());
    }

    private static ClipContext context(Vec3 from, Vec3 to, Entity viewer) {
        return new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer);
    }

    /** The level behind a portal that can be looked through right now, or null. */
    private static ClientLevel open(PortalSnapshot portal) {
        RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
        return world == null || PortalOpenAnimation.openness(portal, world) < 1.0F ? null : world.level();
    }

    private static PortalSnapshot first(ClientLevel level, Vec3D from, Vec3D to) {
        UUID player = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        String here = Convert.dimensionId(level.dimension());
        PortalSnapshot best = null;
        double nearest = Double.MAX_VALUE;
        for (PortalEntity entity : level.getEntitiesOfClass(PortalEntity.class,
            new AABB(Convert.vec(from), Convert.vec(to)).inflate(1.0))) {
            PortalSnapshot portal = entity.snapshot();
            UUID owner = entity.spec() == null ? null : entity.spec().owner();
            if (portal == null || owner != null && !owner.equals(player) || portal.hasFlag(PortalFlags.MIRROR)
                || portal.targetDimension().equals(here)) {
                continue;
            }
            double at = portal.crossingFraction(from, to, 0.0);
            if (at < nearest) {
                nearest = at;
                best = portal;
            }
        }
        return best;
    }

    private static Entity viewer(Camera camera) {
        //? if >=1.21.2 {
        /*return camera.entity();
        *///?} else {
        return camera.getEntity();
        //?}
    }

    private static Vec3 position(Camera camera) {
        //? if >=1.21.2 {
        /*return camera.position();
        *///?} else {
        return camera.getPosition();
        //?}
    }

    private static float partialTick() {
        Minecraft mc = Minecraft.getInstance();
        //? if >=1.21.2 {
        /*return mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        *///?} elif =1.21.1 {
        return mc.getTimer().getGameTimeDeltaPartialTick(true);
        //?} else {
        /*return mc.getFrameTime();
        *///?}
    }
}
