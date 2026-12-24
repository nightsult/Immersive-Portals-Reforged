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
    // A chunk that is still being generated queues itself again. While the server closes, vanilla would run it over and
    // over in the same pass, and generation only goes on between passes, in what is left of one millisecond: a pass
    // has to be short, so it takes every queued chunk once.
    @WrapOperation(method = "processUnloads", require = 0,
        at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object ipreforged$stopRequeueLoop(Queue<?> queue, Operation<Object> original, @Share("polls") LocalIntRef polls,
                                              @Share("queued") LocalIntRef queued) {
        if (polls.get() == 0) {
            queued.set(queue.size());
        }
        polls.set(polls.get() + 1);
        return polls.get() > queued.get() ? null : original.call(queue);
    }
    //?}
}
