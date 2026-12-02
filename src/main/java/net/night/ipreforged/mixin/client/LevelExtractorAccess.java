package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelExtractor.class)
public interface LevelExtractorAccess {

    @Accessor("levelRenderState")
    LevelRenderState ipreforged$levelRenderState();

    @Mutable
    @Accessor("levelRenderState")
    void ipreforged$setLevelRenderState(LevelRenderState state);
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface LevelExtractorAccess {
}
//?}
