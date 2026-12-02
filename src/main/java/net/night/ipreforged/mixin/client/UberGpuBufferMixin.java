package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import com.mojang.blaze3d.vertex.UberGpuBuffer;
import net.night.ipreforged.client.view.ChunkCompileLimiter;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.ByteBuffer;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=1.21.2 {
/*@Mixin(UberGpuBuffer.class)
public abstract class UberGpuBufferMixin {

    @Inject(method = "addAllocation", at = @At("RETURN"), require = 0)
    private void ipreforged$meterStaged(Object key, UberGpuBuffer.UploadCallback<?> callback, ByteBuffer data,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            ChunkCompileLimiter.staged(data.remaining());
        }
    }
}
*///?} else {
@Mixin(Minecraft.class)
public abstract class UberGpuBufferMixin {
}
//?}
