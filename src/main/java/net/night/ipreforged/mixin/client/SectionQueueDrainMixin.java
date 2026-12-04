package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import net.minecraft.client.Minecraft;
*///?} elif >=1.21.2 {
/*import net.minecraft.TracingExecutor;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=26.3 {
/*@Mixin(Minecraft.class)
public abstract class SectionQueueDrainMixin {
}
*///?} elif >=1.21.2 {
/*@Mixin(SectionRenderDispatcher.class)
public abstract class SectionQueueDrainMixin {

    @Shadow
    @Final
    private TracingExecutor executor;
    @Shadow
    private volatile boolean closed;

    @Shadow
    private void runTask() {
        throw new AssertionError();
    }

    @Shadow
    public abstract int getCompileQueueSize();

    @Shadow
    public abstract int getFreeBufferCount();

    @Inject(method = "runTask", at = @At("RETURN"))
    private void ipreforged$keepDraining(CallbackInfo ci) {
        if (!closed && getCompileQueueSize() > 0 && getFreeBufferCount() > 0) {
            executor.execute(() -> runTask());
        }
    }
}
*///?} else {
@Mixin(Minecraft.class)
public abstract class SectionQueueDrainMixin {
}
//?}
