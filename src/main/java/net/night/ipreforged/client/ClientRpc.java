package net.night.ipreforged.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteSide;
import net.night.ipreforged.net.RpcPayload;
import net.night.ipreforged.rpc.RpcHandler;
import net.night.ipreforged.rpc.RpcPackets;
import net.night.nightlib.api.ProfiledSection;

public final class ClientRpc {

    private ClientRpc() {
    }

    public static void send(String target, Object[] args) {
        ClientPacketListener connection = connection();
        connection.send(RpcPackets.toServerPacket(connection.registryAccess(), target, args));
    }

    public static Packet<?> packet(String target, Object[] args) {
        return RpcPackets.toServerPacket(connection().registryAccess(), target, args);
    }

    private static ClientPacketListener connection() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            throw new IllegalStateException("Remote calls to the server need a world to be open");
        }
        return connection;
    }

    public static void onCall(RpcPayload call) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) {
            return;
        }
        Throwable problem;
        try (ProfiledSection ignored = Reforged.PROFILER.start("remote_calls")) {
            problem = RpcHandler.run(call, RemoteSide.CLIENT, null, connection.registryAccess());
        }
        if (problem != null) {
            RpcHandler.report("from the server", call, problem);
            if (mc.player != null && RpcHandler.mayShow()) {
                mc.player.sendSystemMessage(Component.literal("This game could not run a remote call from the server ("
                    + call.target() + "); the log says why.").withStyle(ChatFormatting.RED));
            }
        }
    }
}
