package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.night.ipreforged.client.view.TerrainGrid;
import net.night.ipreforged.client.view.TerrainGridHost;
import net.night.ipreforged.client.view.TerrainGrids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.3 {
/^import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.ChunkLoadingRenderState;
^///?} else {
import net.minecraft.world.level.ChunkPos;
//?}
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=1.21.2 {
/*@Mixin(LevelRenderer.class)
public abstract class TerrainGridRendererMixin implements TerrainGridHost {

    @Shadow
    @Final
    @Mutable
    private SectionOcclusionGraph sectionOcclusionGraph;
    @Shadow
    @Final
    @Mutable
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
    @Shadow
    @Final
    @Mutable
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> nearbyVisibleSections;
    @Shadow
    private ViewArea viewArea;
    @Shadow
    private SectionRenderDispatcher sectionRenderDispatcher;
    @Shadow
    private BlockPos lastTranslucentSortBlockPos;
    @Shadow
    private int translucencyResortIterationIndex;
    //? if <26.3 {
    @Shadow
    private int lastCameraSectionX;
    @Shadow
    private int lastCameraSectionY;
    @Shadow
    private int lastCameraSectionZ;
    @Shadow
    private double prevCamX;
    @Shadow
    private double prevCamY;
    @Shadow
    private double prevCamZ;
    @Shadow
    private double prevCamRotX;
    @Shadow
    private double prevCamRotY;
    @Shadow
    private boolean lastSmartCull;
    //?}

    @Unique
    private volatile TerrainGrids ipreforged$grids;

    @Override
    public TerrainGrids ipreforged$grids() {
        return ipreforged$grids;
    }

    @Override
    public void ipreforged$setGrids(TerrainGrids grids) {
        ipreforged$grids = grids;
    }

    @Override
    public void ipreforged$storeGrid(TerrainGrid grid) {
        grid.graph = sectionOcclusionGraph;
        grid.visibleSections = visibleSections;
        grid.nearbyVisibleSections = nearbyVisibleSections;
        grid.viewArea = viewArea;
        grid.lastTranslucentSortBlockPos = lastTranslucentSortBlockPos;
        grid.translucencyResortIterationIndex = translucencyResortIterationIndex;
        //? if <26.3 {
        grid.lastCameraSectionX = lastCameraSectionX;
        grid.lastCameraSectionY = lastCameraSectionY;
        grid.lastCameraSectionZ = lastCameraSectionZ;
        grid.prevCamX = prevCamX;
        grid.prevCamY = prevCamY;
        grid.prevCamZ = prevCamZ;
        grid.prevCamRotX = prevCamRotX;
        grid.prevCamRotY = prevCamRotY;
        grid.lastSmartCull = lastSmartCull;
        //?}
        if (sectionRenderDispatcher != null) {
            grid.cameraPosition = ((SectionRenderDispatcherAccess) sectionRenderDispatcher).ipreforged$cameraPosition().get();
        }
    }

    @Override
    public void ipreforged$loadGrid(TerrainGrid grid) {
        sectionOcclusionGraph = grid.graph;
        visibleSections = grid.visibleSections;
        nearbyVisibleSections = grid.nearbyVisibleSections;
        viewArea = grid.viewArea;
        lastTranslucentSortBlockPos = grid.lastTranslucentSortBlockPos;
        translucencyResortIterationIndex = grid.translucencyResortIterationIndex;
        //? if <26.3 {
        lastCameraSectionX = grid.lastCameraSectionX;
        lastCameraSectionY = grid.lastCameraSectionY;
        lastCameraSectionZ = grid.lastCameraSectionZ;
        prevCamX = grid.prevCamX;
        prevCamY = grid.prevCamY;
        prevCamZ = grid.prevCamZ;
        prevCamRotX = grid.prevCamRotX;
        prevCamRotY = grid.prevCamRotY;
        lastSmartCull = grid.lastSmartCull;
        //?}
        if (sectionRenderDispatcher != null) {
            ((SectionRenderDispatcherAccess) sectionRenderDispatcher).ipreforged$cameraPosition().set(grid.cameraPosition);
        }
    }

    //? if >=26.3 {
    /^@Inject(method = {"invalidateCompiledGeometry", "resetLevelRenderData"}, at = @At("HEAD"))
    private void ipreforged$keepOwnGrid(CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids;
        if (grids != null) {
            grids.reset();
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph;update(Lnet/minecraft/client/renderer/state/level/CameraRenderState;ILnet/minecraft/client/renderer/state/level/ChunkLoadingRenderState;)V"))
    private void ipreforged$shareChunkLoading(SectionOcclusionGraph graph, CameraRenderState camera, int fov,
                                              ChunkLoadingRenderState loading, Operation<Void> original) {
        original.call(graph, camera, fov, loading);
        TerrainGrids grids = ipreforged$grids;
        if (grids != null && grids.hasExtras()) {
            grids.shareChunkLoading(graph, loading);
        }
    }

    @Inject(method = "resize", at = @At("TAIL"))
    private void ipreforged$resizeEveryGrid(CallbackInfo ci) {
        ipreforged$invalidateEveryGrid();
    }
    ^///?} else {
    @Inject(method = {"allChanged", "setLevel"}, at = @At("HEAD"))
    private void ipreforged$keepOwnGrid(CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids;
        if (grids != null) {
            grids.reset();
        }
    }

    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"), cancellable = true)
    private void ipreforged$dirtyEveryGrid(int sectionX, int sectionY, int sectionZ, boolean playerChanged, CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids;
        if (grids != null && grids.hasExtras()) {
            for (TerrainGrid grid : grids.grids()) {
                ViewArea area = grid == grids.active() ? viewArea : grid.viewArea;
                if (area != null) {
                    area.setDirty(sectionX, sectionY, sectionZ, playerChanged);
                }
            }
            ci.cancel();
        }
    }

    @Inject(method = "onSectionBecomingNonEmpty", at = @At("HEAD"), cancellable = true)
    private void ipreforged$nonEmptyEveryGrid(long sectionNode, CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids;
        if (grids != null && grids.hasExtras()) {
            for (TerrainGrid grid : grids.grids()) {
                ViewArea area = grid == grids.active() ? viewArea : grid.viewArea;
                SectionRenderDispatcher.RenderSection section = area == null ? null
                    : ((ViewAreaAccess) area).ipreforged$getRenderSection(sectionNode);
                if (section != null) {
                    grid.graph.schedulePropagationFrom(section);
                    section.setWasPreviouslyEmpty(true);
                }
            }
            ci.cancel();
        }
    }

    @Inject(method = "onChunkReadyToRender", at = @At("HEAD"), cancellable = true)
    private void ipreforged$readyForEveryGrid(ChunkPos pos, CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids;
        if (grids != null && grids.hasExtras()) {
            for (TerrainGrid grid : grids.grids()) {
                grid.graph.onChunkReadyToRender(pos);
            }
            ci.cancel();
        }
    }

    @Inject(method = "needsUpdate", at = @At("HEAD"))
    private void ipreforged$updateEveryGrid(CallbackInfo ci) {
        ipreforged$invalidateEveryGrid();
    }

    @Inject(method = "addRecentlyCompiledSection", at = @At("HEAD"), cancellable = true)
    private void ipreforged$compiledForEveryGrid(SectionRenderDispatcher.RenderSection section, CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids;
        SectionOcclusionGraph[] graphs = grids == null ? null : grids.graphs();
        if (graphs != null && graphs.length > 1) {
            for (SectionOcclusionGraph graph : graphs) {
                graph.schedulePropagationFrom(section);
            }
            ci.cancel();
        }
    }
    //?}

    @Unique
    private void ipreforged$invalidateEveryGrid() {
        TerrainGrids grids = ipreforged$grids;
        if (grids != null && grids.hasExtras()) {
            for (TerrainGrid grid : grids.grids()) {
                grid.graph.invalidate();
            }
        }
    }
}
*///?} else {
@Mixin(Minecraft.class)
public abstract class TerrainGridRendererMixin {
}
//?}
