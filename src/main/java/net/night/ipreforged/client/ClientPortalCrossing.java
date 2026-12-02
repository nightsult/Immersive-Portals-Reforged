package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.client.dev.FrameRecorder;
import net.night.ipreforged.client.view.RemoteLevelManager;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.Traversal;
import net.night.ipreforged.net.CrossingPayload;
import net.night.ipreforged.portal.PortalEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
//? if >=1.21 {
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
*///?}

public final class ClientPortalCrossing {

    private static final double MAX_STEP = 32.0;
    private static final double SEARCH_MARGIN = 2.0;
    private static final double BOB_FADE_DISTANCE = 0.5;
    private static final double BOB_STILL_DISTANCE = 0.1;

    private static Vec3D lastEye;
    private static ClientLevel lastLevel;
    private static boolean positionSet;
    private static float bobScale = 1.0F;

    private ClientPortalCrossing() {
    }

    public static void beforeFrame(float partialTick) {
        FrameRecorder.frameStart(Minecraft.getInstance());
        step(partialTick);
        bobScale = computeBobScale(partialTick);
    }

    public static void beforeTick() {
        step(1.0F);
    }

    public static void serverSetPosition() {
        positionSet = true;
    }

    public static float bobScale() {
        return bobScale;
    }

    private static void step(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null || mc.getConnection() == null) {
            lastEye = null;
            return;
        }
        if (LevelScope.active() || RenderViews.isRenderingPortalView()) {
            return;
        }
        Vec3D eye = Convert.vec(player.getEyePosition(partialTick));
        Vec3D from = lastEye;
        boolean walked = from != null && level == lastLevel && !positionSet && from.distanceSquaredTo(eye) <= MAX_STEP * MAX_STEP;
        lastEye = eye;
        lastLevel = level;
        positionSet = false;
        if (!walked || from.distanceSquaredTo(eye) == 0.0 || player.isPassenger() || player.isVehicle() || player.isSpectator()) {
            return;
        }
        String dimension = Convert.dimensionId(level.dimension());
        AABB area = new AABB(Convert.vec(from), Convert.vec(eye)).inflate(SEARCH_MARGIN);
        Optional<Traversal.Crossing> hit = Traversal.firstCrossing(portalsIn(level, player, area), from, eye,
            p -> !p.hasFlag(PortalFlags.MIRROR) && !p.targetDimension().equals(dimension), 0.0);
        hit.ifPresent(crossing -> cross(mc, player, level, crossing.portal(), partialTick));
    }

    private static void cross(Minecraft mc, LocalPlayer player, ClientLevel level, PortalSnapshot portal, float partialTick) {
        Vec3 eye = new Vec3(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
        Vec3 velocity = player.getDeltaMovement();
        String fromDimension = Convert.dimensionId(level.dimension());
        boolean switched = RemoteLevelManager.crossLocally(portal);
        send(mc, new CrossingPayload(portal.id(), fromDimension, eye.x, eye.y, eye.z, velocity.x, velocity.y, velocity.z,
            switched));
        if (switched) {
            lastEye = Convert.vec(player.getEyePosition(partialTick));
            lastLevel = mc.level;
        } else {
            Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG)
                .log("Went through a portal into {}, which the client does not hold yet: the server moves the player",
                    portal.targetDimension());
        }
    }

    private static List<PortalSnapshot> portalsIn(ClientLevel level, LocalPlayer player, AABB area) {
        List<PortalSnapshot> out = new ArrayList<>();
        for (PortalEntity portal : level.getEntitiesOfClass(PortalEntity.class, area)) {
            PortalSnapshot snapshot = portal.snapshot();
            UUID owner = portal.spec() == null ? null : portal.spec().owner();
            if (snapshot != null && (owner == null || owner.equals(player.getUUID()))) {
                out.add(snapshot);
            }
        }
        return out;
    }

    private static float computeBobScale(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return 1.0F;
        }
        Vec3D eye = Convert.vec(player.getEyePosition(partialTick));
        AABB area = new AABB(Convert.vec(eye), Convert.vec(eye)).inflate(BOB_FADE_DISTANCE + 1.0);
        double scale = 1.0;
        for (PortalSnapshot portal : portalsIn(mc.level, player, area)) {
            if (portal.distanceTo(eye) > BOB_FADE_DISTANCE) {
                continue;
            }
            double distance = Math.abs(portal.plane().signedDistance(eye));
            scale = Math.min(scale, (distance - BOB_STILL_DISTANCE) / (BOB_FADE_DISTANCE - BOB_STILL_DISTANCE));
        }
        return (float) Math.max(0.0, Math.min(1.0, scale));
    }

    private static void send(Minecraft mc, CrossingPayload payload) {
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) {
            return;
        }
        //? if >=1.21 {
        connection.send(new ServerboundCustomPayloadPacket(payload));
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        payload.write(buf);
        connection.send(new ServerboundCustomPayloadPacket(CrossingPayload.ID, buf));
        *///?}
    }
}
