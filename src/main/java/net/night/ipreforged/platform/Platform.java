package net.night.ipreforged.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;

public interface Platform {

    String loaderId();

    boolean isModLoaded(String modId);

    boolean isClientDist();

    Path configDir();

    boolean clientHasMod(ServerPlayer player);

    void onPlayerChangedLevel(ServerPlayer player, ServerLevel from, ServerLevel to);
}
