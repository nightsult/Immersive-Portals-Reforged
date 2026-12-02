package net.night.ipreforged.mixin.client;

//? if =1.20.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.night.ipreforged.client.view.RemoteLevelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkRenderDispatcher.class)
public abstract class SectionBuilderLimitMixin {

    @WrapOperation(method = "<init>*", at = @At(value = "INVOKE", target = "Ljava/lang/Runtime;availableProcessors()I"))
    private int ipreforged$limitBuildersForViews(Runtime runtime, Operation<Integer> original) {
        int processors = original.call(runtime);
        return RemoteLevelManager.creatingRenderer() ? Math.min(processors, 2) : processors;
    }
}
*///?} else {
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Minecraft.class)
public abstract class SectionBuilderLimitMixin {
}
//?}
