package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.thread.ReentrantBlockableEventLoop;
import net.night.ipreforged.client.ModPayloads;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ReentrantBlockableEventLoop.class)
public abstract class ModPayloadTasksMixin {

    @ModifyReturnValue(method = "runningTask", at = @At("RETURN"))
    private boolean ipreforged$runInScope(boolean running) {
        return running && !ModPayloads.runTasksNow(this);
    }
}
