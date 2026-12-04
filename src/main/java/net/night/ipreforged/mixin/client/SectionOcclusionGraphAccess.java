package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicBoolean;
//? if >=26.3 {
/^import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
^///?}

@Mixin(SectionOcclusionGraph.class)
public interface SectionOcclusionGraphAccess {

    @Accessor("needsFrustumUpdate")
    AtomicBoolean ipreforged$needsFrustumUpdate();

    //? if >=26.3 {
    /^@Accessor("emptySections")
    LongOpenHashSet ipreforged$emptySections();

    @Accessor("loadedChunks")
    LongOpenHashSet ipreforged$loadedChunks();
    ^///?}
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface SectionOcclusionGraphAccess {
}
//?}
