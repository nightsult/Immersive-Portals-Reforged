package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderPipelines.class)
public interface RenderPipelinesInvoker {

    @Invoker("register")
    static RenderPipeline ipreforged$register(RenderPipeline pipeline) {
        throw new AssertionError();
    }
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface RenderPipelinesInvoker {
}
//?}
