package net.night.ipreforged.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.event.TeleportEvents;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.bridge.Versioned;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.PortalSpec;
import net.night.ipreforged.core.portal.Traversal;
import net.night.ipreforged.mixin.TeleportAwaitAccessor;
import net.night.ipreforged.net.CrossingPayload;
import net.night.ipreforged.portal.PortalEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class TeleportHandler {

    private static final int COOLDOWN_TICKS = 2;
    private static final double MAX_STEP = 32.0;
    private static final double TRACK_MARGIN = 4.0;

    private static final Map<ServerLevel, List<PortalEntity>> ACTIVE = new IdentityHashMap<>();
    private static final Map<UUID, Integer> LAST_TELEPORT = new HashMap<>();
    private static Map<UUID, Vec3D> previousEyes = new HashMap<>();

    private TeleportHandler() {
    }

    public static void markActive(PortalEntity portal) {
        if (portal.level() instanceof ServerLevel level) {
            ACTIVE.computeIfAbsent(level, k -> new ArrayList<>()).add(portal);
        }
    }

    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        Map<UUID, Vec3D> currentEyes = new HashMap<>();
        if (!ACTIVE.isEmpty()) {
            List<Map.Entry<ServerLevel, List<PortalEntity>>> batch = new ArrayList<>(ACTIVE.entrySet());
            ACTIVE.clear();
            for (Map.Entry<ServerLevel, List<PortalEntity>> e : batch) {
                processLevel(server, e.getKey(), e.getValue(), now, currentEyes);
            }
        }
        previousEyes = currentEyes;
        if (now % 200 == 0) {
            LAST_TELEPORT.values().removeIf(t -> now - t > COOLDOWN_TICKS);
        }
    }

    private static void processLevel(MinecraftServer server, ServerLevel level, List<PortalEntity> portals, int now,
                                     Map<UUID, Vec3D> currentEyes) {
        Map<Entity, List<PortalSnapshot>> candidates = new LinkedHashMap<>();
        for (PortalEntity portal : portals) {
            PortalSnapshot snap = portal.isRemoved() ? null : portal.snapshot();
            if (snap == null || !snap.hasFlag(PortalFlags.TELEPORTABLE)) {
                continue;
            }
            PortalSpec spec = portal.spec();
            for (Entity entity : level.getEntities((Entity) null, Convert.box(snap.bounds()).inflate(TRACK_MARGIN),
                e -> !(e instanceof PortalEntity) && e.isAlive() && !e.isPassenger() && !e.isVehicle()
                    && !Versioned.isSpectator(e))) {
                if (spec.owner() != null && !spec.owner().equals(entity.getUUID())) {
                    continue;
                }
                candidates.computeIfAbsent(entity, k -> new ArrayList<>()).add(snap);
            }
        }
        for (Map.Entry<Entity, List<PortalSnapshot>> c : candidates.entrySet()) {
            Entity entity = c.getKey();
            UUID id = entity.getUUID();
            Vec3D to = Convert.vec(entity.getEyePosition());
            Vec3D from = previousEyes.get(id);
            if (from == null) {
                from = Convert.vec(entity.getEyePosition(0.0F));
            }
            currentEyes.put(id, to);
            Integer last = LAST_TELEPORT.get(id);
            if (last != null && now - last <= COOLDOWN_TICKS) {
                continue;
            }
            if (from.distanceSquaredTo(to) > MAX_STEP * MAX_STEP) {
                continue;
            }
            boolean clientCrosses = entity instanceof ServerPlayer player && SeamlessTravel.available(player);
            Optional<Traversal.Crossing> crossing = Traversal.firstCrossing(c.getValue(), from, to,
                p -> !clientCrosses || p.targetDimension().equals(p.dimension()));
            if (crossing.isPresent()) {
                PortalSnapshot p = crossing.get().portal();
                Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG).log("Portal crossing: {} {} -> {} through {} ({} -> {})", entity.getName().getString(),
                    from, to, p.id(), p.dimension(), p.targetDimension());
                Entity moved = teleport(server, entity, crossing.get().portal(), to, Convert.vec(entity.getDeltaMovement()),
                    now, false);
                if (moved != null) {
                    currentEyes.put(moved.getUUID(), Convert.vec(moved.getEyePosition()));
                }
            }
        }
    }

    private static final double CLAIM_MAX_DRIFT = 16.0;
    private static final double CLAIM_MAX_PORTAL_DISTANCE = 20.0;
    private static final double CLAIM_FRONT_TOLERANCE = 1.0;

    public static void onClientCrossing(ServerPlayer player, CrossingPayload claim) {
        if (player.isRemoved() || !player.isAlive() || !SeamlessTravel.available(player)) {
            return;
        }
        //? if >=1.21.2 {
        /*ServerLevel level = player.level();
        *///?} else {
        ServerLevel level = player.serverLevel();
        //?}
        MinecraftServer server = level.getServer();
        Vec3D eye = new Vec3D(claim.eyeX(), claim.eyeY(), claim.eyeZ());
        PortalSnapshot snap = null;
        String refusal;
        Entity found = level.getEntity(claim.portal());
        if (!Convert.dimensionId(level.dimension()).equals(claim.fromDimension())) {
            refusal = "the player is in " + Convert.dimensionId(level.dimension());
        } else if (!(found instanceof PortalEntity portal) || portal.isRemoved() || (snap = portal.snapshot()) == null) {
            refusal = "no such portal here";
        } else if (!snap.hasFlag(PortalFlags.TELEPORTABLE) || snap.hasFlag(PortalFlags.MIRROR)
            || snap.targetDimension().equals(snap.dimension())) {
            refusal = "the portal does not lead to another dimension";
        } else if (portal.spec() != null && portal.spec().owner() != null && !portal.spec().owner().equals(player.getUUID())) {
            refusal = "the portal belongs to someone else";
        } else if (player.isPassenger() || player.isVehicle() || Versioned.isSpectator(player)) {
            refusal = "the player cannot travel now";
        } else if (((TeleportAwaitAccessor) player.connection).ipreforged$awaitingPosition() != null) {
            refusal = "a teleport is waiting for the client's confirmation";
        } else if (eye.distanceSquaredTo(Convert.vec(player.getEyePosition())) > CLAIM_MAX_DRIFT * CLAIM_MAX_DRIFT) {
            refusal = "too far from where the server has the player";
        } else if (snap.distanceTo(eye) > CLAIM_MAX_PORTAL_DISTANCE || snap.plane().signedDistance(eye) > CLAIM_FRONT_TOLERANCE) {
            refusal = "the eye has not gone through the portal";
        } else if (server.getLevel(Ids.dimension(snap.targetDimension())) == null) {
            refusal = "the destination does not exist";
        } else {
            refusal = null;
        }
        if (refusal == null) {
            Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG)
                .log("Portal crossing reported by the client: {} at {} through {} ({} -> {})", player.getName().getString(),
                    eye, snap.id(), snap.dimension(), snap.targetDimension());
            Entity moved = teleport(server, player, snap, eye, new Vec3D(claim.velocityX(), claim.velocityY(), claim.velocityZ()),
                server.getTickCount(), claim.switched());
            if (moved != null) {
                previousEyes.put(moved.getUUID(), Convert.vec(moved.getEyePosition()));
                return;
            }
            refusal = "a listener cancelled the teleport";
        }
        Reforged.LOG.info("Refused the portal crossing reported by {}'s client: {}", player.getName().getString(), refusal);
        if (claim.switched()) {
            SeamlessTravel.sendBack(player);
        }
    }

    private static Entity teleport(MinecraftServer server, Entity entity, PortalSnapshot snap, Vec3D eye, Vec3D velocity, int now,
                                   boolean clientSwitched) {
        ServerLevel destination = server.getLevel(Ids.dimension(snap.targetDimension()));
        if (destination == null) {
            return null;
        }
        Traversal.Carried carried = Traversal.carry(snap, eye, velocity, entity.getYRot(), entity.getXRot());
        double eyeHeight = entity.getEyeHeight();
        Vec3 feet = new Vec3(carried.position().x(), carried.position().y() - eyeHeight, carried.position().z());

        TeleportEvents.Pending pending = new TeleportEvents.Pending(entity, snap, destination.dimension(), feet);
        TeleportEvents.BEFORE.invoker().onBeforeTeleport(pending);
        if (pending.isCancelled()) {
            return null;
        }
        var from = entity.level().dimension();
        LAST_TELEPORT.put(entity.getUUID(), now);
        Entity moved;
        if (entity instanceof ServerPlayer player && destination != entity.level() && SeamlessTravel.available(player)) {
            moved = SeamlessTravel.move(player, destination, snap, feet, (float) carried.yaw(), (float) carried.pitch(),
                Convert.vec(carried.velocity()), clientSwitched);
        } else {
            moved = Versioned.teleport(entity, destination, feet, Convert.vec(carried.velocity()),
                (float) carried.yaw(), (float) carried.pitch());
        }
        if (moved != null) {
            LAST_TELEPORT.put(moved.getUUID(), now);
            TeleportEvents.AFTER.invoker().onAfterTeleport(moved, snap, from, destination.dimension());
        }
        return moved;
    }

    public static void reset() {
        ACTIVE.clear();
        LAST_TELEPORT.clear();
        previousEyes = new HashMap<>();
    }
}
