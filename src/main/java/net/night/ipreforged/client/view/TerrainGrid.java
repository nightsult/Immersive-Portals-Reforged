package net.night.ipreforged.client.view;

//? if >=1.21.2 {
/*import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.core.math.Vec3D;
//? if >=26.3 {
/^import net.minecraft.client.SectionUpdateTracker;
^///?}

import java.util.UUID;

public final class TerrainGrid {

    public SectionOcclusionGraph graph;
    public ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
    public ObjectArrayList<SectionRenderDispatcher.RenderSection> nearbyVisibleSections;
    public ViewArea viewArea;
    public BlockPos lastTranslucentSortBlockPos;
    public int translucencyResortIterationIndex;
    public double prevCamRotX = Double.MIN_VALUE;
    public double prevCamRotY = Double.MIN_VALUE;
    public Vec3 cameraPosition = Vec3.ZERO;
    //? if >=26.3 {
    /^public SectionUpdateTracker sectionUpdateTracker;
    ^///?} else {
    public int lastCameraSectionX = Integer.MIN_VALUE;
    public int lastCameraSectionY = Integer.MIN_VALUE;
    public int lastCameraSectionZ = Integer.MIN_VALUE;
    public double prevCamX = Double.MIN_VALUE;
    public double prevCamY = Double.MIN_VALUE;
    public double prevCamZ = Double.MIN_VALUE;
    public boolean lastSmartCull = true;
    //?}

    UUID leader;
    UUID culledFor;
    Vec3D anchor;
    long claimedFrame = -1L;
    long lastUsed;
}
*///?} else {
public final class TerrainGrid {
}
//?}
