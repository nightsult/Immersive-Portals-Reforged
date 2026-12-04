package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.night.ipreforged.client.view.TerrainGrid;
import net.night.ipreforged.client.view.TerrainGridHost;
import net.night.ipreforged.client.view.TerrainGridState;
import net.night.ipreforged.client.view.TerrainGrids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=26.3 {
/*@Mixin(LevelExtractor.class)
public abstract class TerrainGridExtractorMixin implements TerrainGridState {

    @Shadow
    private SectionUpdateTracker sectionUpdateTracker;
    @Shadow
    private double prevCamRotX;
    @Shadow
    private double prevCamRotY;
    @Shadow
    @Final
    private LevelRenderer levelRenderer;

    @Override
    public void ipreforged$storeGrid(TerrainGrid grid) {
        grid.sectionUpdateTracker = sectionUpdateTracker;
        grid.prevCamRotX = prevCamRotX;
        grid.prevCamRotY = prevCamRotY;
    }

    @Override
    public void ipreforged$loadGrid(TerrainGrid grid) {
        sectionUpdateTracker = grid.sectionUpdateTracker;
        prevCamRotX = grid.prevCamRotX;
        prevCamRotY = grid.prevCamRotY;
    }

    @Inject(method = {"allChanged", "setLevel"}, at = @At("HEAD"))
    private void ipreforged$keepOwnGrid(CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids();
        if (grids != null) {
            grids.reset();
        }
    }

    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"), cancellable = true)
    private void ipreforged$dirtyEveryGrid(int sectionX, int sectionY, int sectionZ, boolean playerChanged, CallbackInfo ci) {
        TerrainGrids grids = ipreforged$grids();
        if (grids != null && grids.hasExtras()) {
            for (TerrainGrid grid : grids.grids()) {
                SectionUpdateTracker tracker = grid == grids.active() ? sectionUpdateTracker : grid.sectionUpdateTracker;
                if (tracker != null) {
                    tracker.setDirty(sectionX, sectionY, sectionZ, playerChanged);
                }
            }
            ci.cancel();
        }
    }

    @Unique
    private TerrainGrids ipreforged$grids() {
        return levelRenderer instanceof TerrainGridHost host ? host.ipreforged$grids() : null;
    }
}
*///?} else {
@Mixin(Minecraft.class)
public abstract class TerrainGridExtractorMixin {
}
//?}
