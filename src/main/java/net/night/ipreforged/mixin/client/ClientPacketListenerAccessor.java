package net.night.ipreforged.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPacketListener.class)
public interface ClientPacketListenerAccessor {

    @Accessor("level")
    ClientLevel ipreforged$getLevel();

    @Accessor("level")
    void ipreforged$setLevel(ClientLevel level);

    @Accessor("levelData")
    void ipreforged$setLevelData(ClientLevel.ClientLevelData data);

    @Accessor("serverChunkRadius")
    int ipreforged$getServerChunkRadius();
}
