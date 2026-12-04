package net.night.ipreforged.client.view;

import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.core.plan.ViewPlanner;
//? if >=26.3 {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?} else {
import net.minecraft.client.Camera;
//?}

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Views into one dimension share its remote level renderer. One of them leads: only it moves the renderer's section grid,
 * occlusion graph and sort point, the others cull that graph with their own frustum.
 */
public final class SharedCulling {

    private static boolean following;
    private static boolean refrustum;

    private SharedCulling() {
    }

    public static boolean following() {
        return following;
    }

    public static boolean refrustum() {
        return refrustum;
    }

    static void enter(boolean follower, boolean frustumChanged) {
        following = follower;
        refrustum = frustumChanged;
    }

    static void exit() {
        following = false;
        refrustum = false;
    }

    // the graph's full update reads the camera on a worker thread, after the next view may have moved it
    //? if >=26.3 {
    /*public static CameraRenderState pin(CameraRenderState camera) {
        if (!RenderViews.isRenderingPortalView()) {
            return camera;
        }
        CameraRenderState pinned = new CameraRenderState();
        pinned.pos = camera.pos;
        pinned.blockPos = camera.blockPos;
        pinned.smartCull = camera.smartCull;
        return pinned;
    }
    *///?} else {
    public static Camera pin(Camera camera) {
        return RenderViews.isRenderingPortalView() ? ViewCamera.pinnedAt(camera) : camera;
    }
    //?}

    static void elect(List<ViewPlanner.Node> roots) {
        Map<RemoteLevelManager.Kit, UUID> first = new IdentityHashMap<>();
        Set<RemoteLevelManager.Kit> leaderDrawn = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ViewPlanner.Node node : roots) {
            RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(node.portal().targetDimension());
            if (world == null) {
                continue;
            }
            RemoteLevelManager.Kit kit = world.kit();
            UUID id = node.portal().id();
            first.putIfAbsent(kit, id);
            if (id.equals(kit.leader)) {
                leaderDrawn.add(kit);
            }
        }
        first.forEach((kit, id) -> kit.elect(id, leaderDrawn.contains(kit)));
    }
}
