package net.night.ipreforged.mixin;

import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
//? if =1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Queue;
//?}

@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {

    //? if =1.21.1 {
    private static final int MAX_UNLOADS_PER_PASS = 100_000;

    @WrapOperation(method = "processUnloads", require = 0,
        at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object ipreforged$stopRequeueLoop(Queue<?> queue, Operation<Object> original, @Share("polls") LocalIntRef polls) {
        polls.set(polls.get() + 1);
        return polls.get() > MAX_UNLOADS_PER_PASS ? null : original.call(queue);
    }
    //?}
}
