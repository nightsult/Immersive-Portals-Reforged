package net.night.ipreforged.mixin.client;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

@Mixin(LevelRenderer.class)
public interface LevelRendererStateAccessor {

    //? if >=1.21.2 {
    /*@Accessor("levelRenderState")
    LevelRenderState ipreforged$levelRenderState();

    @Mutable
    @Accessor("levelRenderState")
    void ipreforged$setLevelRenderState(LevelRenderState state);

    @Mutable
    @Accessor("optionsRenderState")
    void ipreforged$setOptionsRenderState(OptionsRenderState state);
    *///?}

    //? if >=26.3 {
    /*@Mutable
    @Accessor("renderBuffers")
    void ipreforged$setRenderBuffers(net.minecraft.client.renderer.RenderBuffers buffers);
    *///?}
}
