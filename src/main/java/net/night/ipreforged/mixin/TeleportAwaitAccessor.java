package net.night.ipreforged.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface TeleportAwaitAccessor {

    @Accessor("awaitingPositionFromClient")
    Vec3 ipreforged$awaitingPosition();

    @Accessor("awaitingPositionFromClient")
    void ipreforged$setAwaitingPosition(Vec3 position);

    @Accessor("awaitingTeleport")
    int ipreforged$awaitingTeleport();

    @Accessor("awaitingTeleport")
    void ipreforged$setAwaitingTeleport(int id);

    @Accessor("awaitingTeleportTime")
    void ipreforged$setAwaitingTeleportTime(int time);

    @Accessor("tickCount")
    int ipreforged$tickCount();
}
