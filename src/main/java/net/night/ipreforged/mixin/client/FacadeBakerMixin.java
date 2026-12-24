package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if =1.20.1 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.night.ipreforged.client.FacadeStore;
import org.spongepowered.asm.mixin.Shadow;

import java.util.concurrent.CompletableFuture;

// Cable Facades bakes from inside this task. Its own baker names classes of Iris: Forge cannot transform it without Iris.
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public abstract class FacadeBakerMixin {

    @Shadow
    protected RenderChunkRegion region;

    @WrapMethod(method = "doTask")
    private CompletableFuture<?> ipreforged$buildForItsLevel(ChunkBufferBuilderPack buffers, Operation<CompletableFuture<?>> original) {
        CompletableFuture<?>[] result = new CompletableFuture<?>[1];
        FacadeStore.building(region == null ? null : ((RenderRegionAccess) region).ipreforged$level(),
            () -> result[0] = original.call(buffers));
        return result[0];
    }
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public abstract class FacadeBakerMixin {
}
//?}
