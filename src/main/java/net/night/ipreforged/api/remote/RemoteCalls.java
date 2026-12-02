package net.night.ipreforged.api.remote;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.night.ipreforged.api.annotation.Experimental;
import net.night.ipreforged.client.ClientRpc;
import net.night.ipreforged.platform.Platforms;
import net.night.ipreforged.rpc.RpcPackets;

import java.util.Objects;

@Experimental
public final class RemoteCalls {

    private RemoteCalls() {
    }

    public static boolean callClient(ServerPlayer player, String target, Object... args) {
        Objects.requireNonNull(player, "player");
        if (!Platforms.get().clientHasMod(player)) {
            return false;
        }
        player.connection.send(RpcPackets.toClientPacket(player.level().registryAccess(), target, args));
        return true;
    }

    public static int callClients(Iterable<? extends ServerPlayer> players, String target, Object... args) {
        Objects.requireNonNull(players, "players");
        Packet<?> packet = null;
        int sent = 0;
        for (ServerPlayer player : players) {
            if (!Platforms.get().clientHasMod(player)) {
                continue;
            }
            if (packet == null) {
                packet = RpcPackets.toClientPacket(player.level().registryAccess(), target, args);
            }
            player.connection.send(packet);
            sent++;
        }
        return sent;
    }

    public static Packet<?> clientCallPacket(MinecraftServer server, String target, Object... args) {
        Objects.requireNonNull(server, "server");
        return RpcPackets.toClientPacket(server.registryAccess(), target, args);
    }

    public static void callServer(String target, Object... args) {
        ClientRpc.send(target, args);
    }

    public static Packet<?> serverCallPacket(String target, Object... args) {
        return ClientRpc.packet(target, args);
    }
}
