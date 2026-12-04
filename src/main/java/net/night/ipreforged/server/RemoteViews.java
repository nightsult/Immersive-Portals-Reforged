package net.night.ipreforged.server;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
//? if >=1.21.2 {
/*import net.minecraft.server.level.TicketType;

import java.util.function.Supplier;
*///?}

public final class RemoteViews {

    public interface PairingSender {
        void send(ServerEntity entity, ServerPlayer player, Consumer<Packet<?>> out);
    }

    private RemoteViews() {
    }

    public static void tick(MinecraftServer server) {
        RemoteViewsImpl.tick(server);
    }

    public static void reset() {
        RemoteViewsImpl.reset();
    }

    public static boolean supported() {
        return RemoteViewsImpl.SUPPORTED;
    }

    public static List<ServerPlayer> portalViewers(ServerLevel level, ChunkPos pos) {
        return RemoteViewsImpl.portalViewers(level, pos);
    }

    public static void forward(ServerPlayer player, ServerLevel level, Packet<?> packet) {
        RemoteViewsImpl.forward(player, level, packet);
    }

    public static void relayEntityPacket(Entity entity, Packet<?> packet, Predicate<ServerPlayer> filter) {
        RemoteEntities.relay(entity, packet, filter);
    }

    public static void entityRemoved(Entity entity) {
        RemoteEntities.removed(entity);
    }

    public static void bindPairing(PairingSender sender) {
        RemoteEntities.pairing = sender;
    }

    //? if >=1.21.2 {
    /*public static void bindTicketTypes(Supplier<TicketType> view, Supplier<TicketType> active) {
        RemoteViewsImpl.bindTicketTypes(view, active);
    }
    *///?}
}
