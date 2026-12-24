package net.night.ipreforged.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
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
import net.night.ipreforged.net.TravelPayload;
import net.night.ipreforged.portal.PortalEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
                if (level.getEntity(p.id()) instanceof PortalEntity portal && portal.spec() != null
                    && BookPortals.thrown(level, portal.spec(), p, entity)) {
                    continue;
                }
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

    private static final int STEP_COOLDOWN_TICKS = 20;
    private static final Map<UUID, Integer> STEPPED = new HashMap<>();

    /** Flat portals: the eye never goes through a pool one block deep, so standing in it is what takes you across. */
    public static void stepIn(ServerLevel level, PortalSnapshot snap, UUID owner) {
        MinecraftServer server = level.getServer();
        int now = server.getTickCount();
        double surface = snap.frame().origin().y() + 0.5;
        List<Entity> inside = level.getEntities((Entity) null, Convert.box(snap.bounds()).inflate(0.0, 1.5, 0.0),
            e -> !(e instanceof PortalEntity) && e.isAlive() && !e.isPassenger() && !e.isVehicle() && !Versioned.isSpectator(e));
        for (Entity entity : inside) {
            if (entity.getY() > surface - 0.1 || Math.max(entity.getY(), entity.yOld) < surface - 1.2
                || !snap.projectsInside(new Vec3D(entity.getX(), surface - 0.5, entity.getZ()))
                || (owner != null && !owner.equals(entity.getUUID()))) {
                continue;
            }
            Integer last = STEPPED.get(entity.getUUID());
            if (last != null && now - last < STEP_COOLDOWN_TICKS && now >= last) {
                continue;
            }
            ServerLevel destination = server.getLevel(Ids.dimension(snap.targetDimension()));
            if (destination == null) {
                return;
            }
            Vec3 feet = besideExit(destination, snap, entity);
            TeleportEvents.Pending pending = new TeleportEvents.Pending(entity, snap, destination.dimension(), feet);
            TeleportEvents.BEFORE.invoker().onBeforeTeleport(pending);
            STEPPED.values().removeIf(t -> now - t >= STEP_COOLDOWN_TICKS);
            STEPPED.put(entity.getUUID(), now);
            if (pending.isCancelled()) {
                continue;
            }
            var from = level.dimension();
            Entity moved = entity instanceof ServerPlayer player && destination != level && SeamlessTravel.available(player)
                ? SeamlessTravel.move(player, destination, TravelPayload.NO_PORTAL, feet, entity.getYRot(), entity.getXRot(),
                    Vec3.ZERO, false)
                : Versioned.teleport(entity, destination, feet, Vec3.ZERO, entity.getYRot(), entity.getXRot());
            if (moved != null) {
                STEPPED.put(moved.getUUID(), now);
                LAST_TELEPORT.put(moved.getUUID(), now);
                TeleportEvents.AFTER.invoker().onAfterTeleport(moved, snap, from, destination.dimension());
            }
        }
    }

    /** Dry ground next to the other pool, so that nobody arrives in it and goes straight back. */
    private static Vec3 besideExit(ServerLevel level, PortalSnapshot snap, Entity entity) {
        Set<BlockPos> pool = new HashSet<>();
        for (BlockPos cell : NetherPortalHandler.openingCells(snap)) {
            Vec3D exit = snap.warp().applyPoint(new Vec3D(cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5));
            pool.add(BlockPos.containing(exit.x(), exit.y(), exit.z()));
        }
        Vec3D wanted = snap.warp().applyPoint(Convert.vec(entity.position()));
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos cell : pool) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos rim = cell.offset(dx, 0, dz);
                    double x = rim.getX() + 0.5 - wanted.x();
                    double z = rim.getZ() + 0.5 - wanted.z();
                    if (pool.contains(rim) || x * x + z * z >= bestDistance) {
                        continue;
                    }
                    AABB body = new AABB(rim.getX() + 0.2, rim.getY() + 1.0, rim.getZ() + 0.2,
                        rim.getX() + 0.8, rim.getY() + 2.8, rim.getZ() + 0.8);
                    if (!level.getBlockState(rim).getCollisionShape(level, rim).isEmpty() && level.noCollision(body)) {
                        best = rim;
                        bestDistance = x * x + z * z;
                    }
                }
            }
        }
        if (best == null) {
            Vec3D exit = snap.exitOrigin();
            return new Vec3(exit.x(), exit.y() + 0.6, exit.z());
        }
        return new Vec3(best.getX() + 0.5, best.getY() + 1.0, best.getZ() + 0.5);
    }

    public static void reset() {
        ACTIVE.clear();
        STEPPED.clear();
        LAST_TELEPORT.clear();
        previousEyes = new HashMap<>();
    }
}
