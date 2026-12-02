package net.night.ipreforged.client.view;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL32;

import java.util.UUID;

final class NearPortalView {

    static final double NEAR = 0.05;
    private static final float[][] SCREEN_CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

    private NearPortalView() {
    }

    static boolean clipsAtExit(PortalSnapshot portal, Vec3D eye) {
        return portal.plane().signedDistance(eye) >= NEAR;
    }

    static boolean clampDepth() {
        //? if >=26.3 {
        /*if (!openGl()) {
            return true;
        }
        *///?}
        boolean already = GL11.glIsEnabled(GL32.GL_DEPTH_CLAMP);
        if (!already) {
            GL11.glEnable(GL32.GL_DEPTH_CLAMP);
        }
        return already;
    }

    //? if >=26.3 {
    /*private static Boolean openGl;

    private static boolean openGl() {
        if (openGl == null) {
            openGl = "OpenGL".equals(com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo().backendName());
        }
        return openGl;
    }
    *///?}

    static void unclampDepth(boolean already) {
        if (!already) {
            GL11.glDisable(GL32.GL_DEPTH_CLAMP);
        }
    }

    static PortalSnapshot find(ClientLevel level, LocalPlayer player, String dimension, Vec3D eye, Matrix4f projection,
                               Matrix4f viewRotation) {
        Matrix4f clipToCamera = new Matrix4f(projection).mul(viewRotation).invert();
        Vec3D forward = ray(clipToCamera, 0.0F, 0.0F);
        Vec3D[] corners = new Vec3D[SCREEN_CORNERS.length];
        double[] nearAlong = new double[SCREEN_CORNERS.length];
        double reach = 0.0;
        for (int i = 0; i < corners.length; i++) {
            corners[i] = ray(clipToCamera, SCREEN_CORNERS[i][0], SCREEN_CORNERS[i][1]);
            double cos = corners[i].dot(forward);
            if (!(cos > 1.0e-3)) {
                return null;
            }
            nearAlong[i] = NEAR / cos;
            reach = Math.max(reach, nearAlong[i]);
        }
        AABB area = new AABB(eye.x(), eye.y(), eye.z(), eye.x(), eye.y(), eye.z()).inflate(reach + 1.0);
        for (PortalEntity entity : level.getEntitiesOfClass(PortalEntity.class, area)) {
            PortalSnapshot portal = entity.snapshot();
            UUID owner = entity.spec() == null ? null : entity.spec().owner();
            if (portal == null || (owner != null && !owner.equals(player.getUUID())) || portal.hasFlag(PortalFlags.MIRROR)
                || portal.targetDimension().equals(dimension)) {
                continue;
            }
            double distance = portal.plane().signedDistance(eye);
            if (!(distance > 0.0) || distance > reach) {
                continue;
            }
            if (fillsScreen(portal, eye, distance, corners, nearAlong)) {
                return portal;
            }
        }
        return null;
    }

    private static boolean fillsScreen(PortalSnapshot portal, Vec3D eye, double distance, Vec3D[] corners, double[] nearAlong) {
        Vec3D normal = portal.plane().normal();
        for (int i = 0; i < corners.length; i++) {
            double approach = -corners[i].dot(normal);
            if (!(approach > 0.0)) {
                return false;
            }
            double along = distance / approach;
            if (along > nearAlong[i] || !portal.projectsInside(eye.add(corners[i].mul(along)))) {
                return false;
            }
        }
        return true;
    }

    private static Vec3D ray(Matrix4f clipToCamera, float x, float y) {
        Vector4f a = clipToCamera.transform(new Vector4f(x, y, 0.0F, 1.0F));
        Vector4f b = clipToCamera.transform(new Vector4f(x, y, 0.5F, 1.0F));
        Vec3D pa = new Vec3D(a.x / a.w, a.y / a.w, a.z / a.w);
        Vec3D pb = new Vec3D(b.x / b.w, b.y / b.w, b.z / b.w);
        Vec3D along = pb.dot(pb) >= pa.dot(pa) ? pb.sub(pa) : pa.sub(pb);
        return along.normalized();
    }
}
