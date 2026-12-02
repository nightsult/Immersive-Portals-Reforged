package net.night.ipreforged.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

@Mixin(GameRenderer.class)
public interface GameRendererFogAccess {
    //? if >=1.21.2 {
    /*@Accessor("fogRenderer")
    FogRenderer ipreforged$fogRenderer();

    @Mutable
    @Accessor("fogRenderer")
    void ipreforged$setFogRenderer(FogRenderer fogRenderer);
    *///?}
}
