package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.client.view.ChunkCompileLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Iterator;
import java.util.List;
//? if >=1.21.2 {
/*import net.minecraft.core.SectionPos;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
*///?} elif =1.21.1 {
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
//?} else {
/*import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
*///?}
//? if >=26.3 {
/*import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SectionUpdateRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
*///?}

//? if >=26.3 {
/*@Mixin(LevelExtractor.class)
*///?} else {
@Mixin(LevelRenderer.class)
//?}
public abstract class ChunkCompileLimiterMixin {

    //? if >=26.3 {
    /*@Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Inject(method = "extract", at = @At("TAIL"), require = 0)
    private void ipreforged$paceMeshing(DeltaTracker deltaTracker, Camera camera, float worldPartialTicks, CallbackInfo ci) {
        List<SectionUpdateRenderState> waiting = levelRenderState.sectionUpdateRenderStates;
        if (waiting.isEmpty()) {
            return;
        }
        List<SectionUpdateRenderState> all = new ArrayList<>(waiting);
        Vec3 eye = camera.position();
        ChunkCompileLimiter.choose(waiting, update -> {
            long node = update.sectionNode();
            return squaredDistance(eye, SectionPos.sectionToBlockCoord(SectionPos.x(node), 8),
                SectionPos.sectionToBlockCoord(SectionPos.y(node), 8), SectionPos.sectionToBlockCoord(SectionPos.z(node), 8));
        }, SectionUpdateRenderState::playerChanged);
        if (waiting.size() == all.size()) {
            return;
        }
        Set<SectionUpdateRenderState> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        kept.addAll(waiting);
        LevelExtractor self = (LevelExtractor) (Object) this;
        for (SectionUpdateRenderState update : all) {
            if (!kept.contains(update)) {
                long node = update.sectionNode();
                self.setSectionDirty(SectionPos.x(node), SectionPos.y(node), SectionPos.z(node));
            }
        }
    }
    *///?} elif >=1.21.2 {
    /*@WrapOperation(method = "compileSections", require = 0,
        at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private Iterator<?> ipreforged$paceMeshing(List<SectionRenderDispatcher.RenderSection> waiting, Operation<Iterator<?>> original,
                                               @Local(argsOnly = true) Camera camera) {
        Vec3 eye = camera.position();
        ChunkCompileLimiter.choose(waiting, section -> {
            long node = section.getSectionNode();
            return squaredDistance(eye, SectionPos.sectionToBlockCoord(SectionPos.x(node), 8),
                SectionPos.sectionToBlockCoord(SectionPos.y(node), 8), SectionPos.sectionToBlockCoord(SectionPos.z(node), 8));
        }, SectionRenderDispatcher.RenderSection::isDirtyFromPlayer);
        return original.call(waiting);
    }
    *///?} elif =1.21.1 {
    @WrapOperation(method = "compileSections", require = 0,
        at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private Iterator<?> ipreforged$paceMeshing(List<SectionRenderDispatcher.RenderSection> waiting, Operation<Iterator<?>> original,
                                               @Local(argsOnly = true) Camera camera) {
        Vec3 eye = camera.getPosition();
        ChunkCompileLimiter.choose(waiting, section -> squaredDistance(eye, section.getOrigin().getX() + 8,
            section.getOrigin().getY() + 8, section.getOrigin().getZ() + 8), SectionRenderDispatcher.RenderSection::isDirtyFromPlayer);
        return original.call(waiting);
    }
    //?} else {
    /*@WrapOperation(method = "compileChunks", require = 0,
        at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private Iterator<?> ipreforged$paceMeshing(List<ChunkRenderDispatcher.RenderChunk> waiting, Operation<Iterator<?>> original,
                                               @Local(argsOnly = true) Camera camera) {
        Vec3 eye = camera.getPosition();
        ChunkCompileLimiter.choose(waiting, section -> squaredDistance(eye, section.getOrigin().getX() + 8,
            section.getOrigin().getY() + 8, section.getOrigin().getZ() + 8), ChunkRenderDispatcher.RenderChunk::isDirtyFromPlayer);
        return original.call(waiting);
    }
    *///?}

    private static double squaredDistance(Vec3 eye, double x, double y, double z) {
        double dx = x - eye.x;
        double dy = y - eye.y;
        double dz = z - eye.z;
        return dx * dx + dy * dy + dz * dz;
    }
}
