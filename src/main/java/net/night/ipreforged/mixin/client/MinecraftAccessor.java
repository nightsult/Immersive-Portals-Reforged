package net.night.ipreforged.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if >=26.3 {
/*import net.minecraft.client.renderer.extract.LevelExtractor;
*///?} else {
import com.mojang.blaze3d.pipeline.RenderTarget;
//?}

@Mixin(Minecraft.class)
public interface MinecraftAccessor {

    @Mutable
    @Accessor("levelRenderer")
    void ipreforged$setLevelRenderer(LevelRenderer renderer);

    //? if >=26.3 {
    /*@Mutable
    @Accessor("levelExtractor")
    void ipreforged$setLevelExtractor(LevelExtractor extractor);
    *///?} else {
    @Mutable
    @Accessor("mainRenderTarget")
    void ipreforged$setMainRenderTarget(RenderTarget target);
    //?}
}
