package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.client.dev.DevSmokeTest;
import net.night.ipreforged.client.view.PortalOpenAnimation;
import net.night.ipreforged.compat.FarsightCompat;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;

import net.night.nightlib.api.ProfiledSection;

import java.util.concurrent.ThreadLocalRandom;

public final class ClientHooks {

    private static final double PARTICLE_RANGE = 24.0;

    private ClientHooks() {
    }

    public static void onClientTickEnd() {
        StallWatchdog.onClientTick();
        Minecraft mc = Minecraft.getInstance();
        if (DevSmokeTest.enabled()) {
            DevSmokeTest.tick(mc);
        }
        RendererCompat.tickClient(mc);
        FarsightCompat.tick();
        ClientLevel level = mc.level;
        FacadeStore.tick(level);
        if (level == null) {
            try (ProfiledSection ignored = Reforged.PROFILER.start("client_levels")) {
                ClientRemoteViews.tick(mc);
            }
            return;
        }
        if (mc.player == null || mc.isPaused()) {
            return;
        }
        emitSurfaceParticles(level, mc.player.getBoundingBox().inflate(PARTICLE_RANGE));
        try (ProfiledSection ignored = Reforged.PROFILER.start("client_levels")) {
            ClientRemoteViews.tick(mc);
        }
    }

    private static void emitSurfaceParticles(ClientLevel level, AABB area) {
        boolean seeThrough = ClientRemoteViews.supported();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        boolean shimmer = !seeThrough || random.nextInt(4) == 0;
        for (PortalEntity portal : level.getEntitiesOfClass(PortalEntity.class, area)) {
            PortalSnapshot snap = portal.snapshot();
            if (snap == null) {
                continue;
            }
            boolean forming = PortalOpenAnimation.isForming(snap.id());
            if (forming || PortalOpenAnimation.isOpening(snap.id())) {
                emitFormingParticles(level, snap, random, forming ? FORMING_DENSITY : FORMING_DENSITY / 4.0);
                continue;
            }
            if (!shimmer || (portal.spec() != null && portal.spec().role() != GroupRole.PRIMARY
                && portal.spec().role() != GroupRole.REVERSE)) {
                continue;
            }
            Rect2D r = snap.shape().bounds();
            int count = seeThrough ? 1 : Math.min(6, 1 + (int) (snap.shape().area() / 4.0));
            for (int i = 0; i < count; i++) {
                double u = r.minU() + random.nextDouble() * r.width();
                double v = r.minV() + random.nextDouble() * r.height();
                if (!snap.shape().contains(u, v)) {
                    continue;
                }
                Vec3D p = snap.frame().toWorld(u, v, 0.05);
                Vec3D drift = snap.frame().normal().mul(0.02);
                level.addParticle(ParticleTypes.REVERSE_PORTAL, p.x(), p.y(), p.z(), drift.x(), drift.y(), drift.z());
            }
        }
    }

    private static final double FORMING_DENSITY = 1.5;

    private static void emitFormingParticles(ClientLevel level, PortalSnapshot snap, ThreadLocalRandom random, double density) {
        Rect2D r = snap.shape().bounds();
        Vec3D normal = snap.frame().normal();
        int count = (int) Math.min(30, Math.ceil(snap.shape().area() * density));
        for (int i = 0; i < count; i++) {
            double u = r.minU() + random.nextDouble() * r.width();
            double v = r.minV() + random.nextDouble() * r.height();
            if (!snap.shape().contains(u, v)) {
                continue;
            }
            double side = random.nextBoolean() ? 1.0 : -1.0;
            Vec3D p = snap.frame().toWorld(u, v, 0.25 * side);
            double out = random.nextDouble() * 2.0 * side;
            level.addParticle(ParticleTypes.PORTAL, p.x(), p.y(), p.z(),
                normal.x() * out + (random.nextDouble() - 0.5) * 0.5,
                normal.y() * out + (random.nextDouble() - 0.5) * 0.5,
                normal.z() * out + (random.nextDouble() - 0.5) * 0.5);
        }
    }
}
