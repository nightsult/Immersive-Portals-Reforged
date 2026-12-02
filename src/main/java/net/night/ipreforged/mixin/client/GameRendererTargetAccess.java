package net.night.ipreforged.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

@Mixin(GameRenderer.class)
public interface GameRendererTargetAccess {
    //? if >=26.3 {
    /*@Mutable
    @Accessor("mainRenderTarget")
    void ipreforged$setMainRenderTarget(RenderTarget target);
    *///?}
}
