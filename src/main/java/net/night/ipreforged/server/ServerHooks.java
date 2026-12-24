package net.night.ipreforged.server;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.command.IprCommand;
import net.night.ipreforged.net.CrossingPayload;
import net.night.nightlib.api.ProfiledSection;

public final class ServerHooks {

    private ServerHooks() {
    }

    public static void onServerTickEnd(MinecraftServer server) {
        PacketRoute.clear();
        ModPortals.tick(server);
        try (ProfiledSection ignored = Reforged.PROFILER.start("teleports")) {
            TeleportHandler.tick(server);
        }
        try (ProfiledSection ignored = Reforged.PROFILER.start("chunk_streaming")) {
            RemoteViews.tick(server);
        }
    }

    public static void onCrossing(ServerPlayer player, CrossingPayload claim) {
        TeleportHandler.onClientCrossing(player, claim);
    }

    public static void onRegisterCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        IprCommand.register(dispatcher);
    }

    public static void onServerStopped(MinecraftServer server) {
        TeleportHandler.reset();
        ModPortals.reset();
        PortalHelper.reset();
        RemoteViews.reset();
    }
}
