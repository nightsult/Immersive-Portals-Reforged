package net.night.ipreforged.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.night.ipreforged.server.SeamlessTravel;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21 {
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.level.chunk.LevelChunk;
//?} else {
/*import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
*///?}

//? if >=1.21 {
@Mixin(PlayerChunkSender.class)
public abstract class PlayerChunkSenderMixin {

    @WrapMethod(method = "markChunkPendingToSend", require = 0)
    private void ipreforged$skipHeldChunk(LevelChunk chunk, Operation<Void> original) {
        if (!SeamlessTravel.clientHolds(this, chunk.getPos())) {
            original.call(chunk);
        }
    }
}
//?} else {
/*@Mixin(ServerPlayer.class)
public abstract class PlayerChunkSenderMixin {

    @WrapMethod(method = "trackChunk", require = 0)
    private void ipreforged$skipHeldChunk(ChunkPos pos, Packet<?> packet, Operation<Void> original) {
        if (!SeamlessTravel.clientHolds(this, pos)) {
            original.call(pos, packet);
        }
    }
}
*///?}
