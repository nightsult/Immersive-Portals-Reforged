package net.night.ipreforged.client.dev;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.ClientAccess;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.client.view.ChunkCompileLimiter;
import net.night.ipreforged.client.view.PortalRenderer;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;

import java.util.Locale;

public final class FrameRecorder {

    private static final boolean SIDE = "side".equals(System.getProperty("ipreforged.devtest", "false"));
    private static final boolean ON = SIDE || "strip".equals(System.getProperty("ipreforged.devtest", "false"));
    private static final double NEAR_PORTAL = SIDE ? 8.0 : 1.5;
    private static final int SHOTS_AFTER_SWITCH = 12;
    private static final int LINES_AFTER_SWITCH = 60;
    private static final int MAX_SHOTS = SIDE ? 3000 : 700;
    private static final boolean SHOTS = !"0".equals(System.getenv("IPR_STRIP_SHOTS"));

    private static long frame;
    private static long lastStart;
    private static long lastStartWall;
    private static long switchFrame = -1_000_000L;
    private static int switches;
    private static int shots;
    private static long closeUpsBefore;
    private static long heldBefore;

    private FrameRecorder() {
    }

    public static boolean on() {
        return ON;
    }

    public static void frameStart(Minecraft mc) {
        if (!ON) {
            return;
        }
        long now = System.nanoTime();
        long length = lastStart == 0 ? 0 : now - lastStart;
        lastStart = now;
        long began = lastStartWall;
        lastStartWall = System.currentTimeMillis();
        long shown = frame++;
        long closeUps = PortalRenderer.closeUpCount();
        boolean closeUp = closeUps != closeUpsBefore;
        closeUpsBefore = closeUps;
        if (mc.player == null || mc.level == null) {
            return;
        }
        Camera camera = ClientAccess.mainCamera(mc);
        //? if >=1.21.2 {
        /*Vec3 eye = camera.position();
        float yaw = camera.yRot();
        float pitch = camera.xRot();
        *///?} else {
        Vec3 eye = camera.getPosition();
        float yaw = camera.getYRot();
        float pitch = camera.getXRot();
        //?}
        double nearest = Double.NaN;
        double best = Double.MAX_VALUE;
        Vec3D at = Convert.vec(eye);
        for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, new AABB(eye, eye).inflate(SIDE ? 8.0 : 4.0))) {
            PortalSnapshot s = portal.snapshot();
            if (s == null) {
                continue;
            }
            double d = s.distanceTo(at);
            if (d < best) {
                best = d;
                nearest = s.plane().signedDistance(at);
            }
        }
        long sinceSwitch = shown - switchFrame;
        boolean near = best <= NEAR_PORTAL;
        boolean afterSwitch = sinceSwitch >= 0 && sinceSwitch <= LINES_AFTER_SWITCH;
        if (!near && !afterSwitch) {
            return;
        }
        boolean shoot = SHOTS && (near || sinceSwitch <= SHOTS_AFTER_SWITCH) && shots < MAX_SHOTS;
        //? if =1.20.1 {
        /*String sections = mc.levelRenderer.getChunkStatistics();
        *///?} elif >=26.3 {
        /*String sections = mc.levelExtractor.sectionStatistics();
        *///?} else {
        String sections = mc.levelRenderer.getSectionStatistics();
        //?}
        long held = ChunkCompileLimiter.heldBack();
        long heldThisFrame = held - heldBefore;
        heldBefore = held;
        Reforged.LOG.info(String.format(Locale.ROOT,
            "[strip] frame %d (%s): %.1f ms from %tT.%<tL, %s, eye %.3f %.3f %.3f, look %.1f %.1f, portal plane %s, views %d%s, %s, "
                + "through the portals " + DevSmokeTest.lastViews().toString().replace("%", "%%") + ", "
                + "meshing held back %d (%d KB a section)%s",
            shown, afterSwitch ? "+" + sinceSwitch : "near", length / 1.0e6, began, Convert.dimensionId(mc.level.dimension()),
            eye.x, eye.y, eye.z, yaw, pitch, Double.isNaN(nearest) ? "-" : String.format(Locale.ROOT, "%.3f", nearest),
            PortalRenderer.viewsLastFrame(), closeUp ? " (close-up)" : "", sections, heldThisFrame,
            (long) (ChunkCompileLimiter.bytesPerSection() / 1024), shoot ? ", shot" : ""));
        if (shoot) {
            shots++;
            String name = String.format(Locale.ROOT, "strip-%05d.png", shown);
            //? if >=1.21.2 {
            /*Screenshot.grab(mc.gameDirectory, name, ClientAccess.mainTarget(mc), 1, message -> { });
            *///?} else {
            Screenshot.grab(mc.gameDirectory, name, ClientAccess.mainTarget(mc), message -> { });
            //?}
        }
    }

    public static void switched(String from, String to) {
        if (!ON) {
            return;
        }
        switches++;
        switchFrame = frame - 1;
        Reforged.LOG.info(String.format(Locale.ROOT, "[strip] switch %d on frame %d at %tT.%<tL: %s -> %s", switches, switchFrame,
            System.currentTimeMillis(), from, to));
    }
}
