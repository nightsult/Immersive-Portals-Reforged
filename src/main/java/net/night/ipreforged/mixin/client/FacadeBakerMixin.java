package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if =1.20.1 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.night.ipreforged.client.FacadeStore;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.function.Function;

@Pseudo
@Mixin(targets = "com.portingdeadmods.cable_facades.client.render.ChunkFacadeBaker", remap = false)
public abstract class FacadeBakerMixin {

    @WrapMethod(method = "bake", remap = false, require = 0)
    private static void ipreforged$bakeForItsLevel(BlockPos origin, BlockAndTintGetter region, Function<?, ?> buffers,
                                                   Operation<Void> original) {
        FacadeStore.building(region instanceof RenderChunkRegion known ? ((RenderRegionAccess) known).ipreforged$level() : null,
            () -> original.call(origin, region, buffers));
    }
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public abstract class FacadeBakerMixin {
}
//?}
