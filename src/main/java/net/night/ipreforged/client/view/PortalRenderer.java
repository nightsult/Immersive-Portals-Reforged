package net.night.ipreforged.client.view;

//? if <1.21.2 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.api.client.ViewInfo;
import net.night.ipreforged.bridge.ClientAccess;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.client.LevelScope;
import net.night.ipreforged.client.dev.CrossingStats;
import net.night.ipreforged.client.dev.DevSmokeTest;
import net.night.ipreforged.compat.IrisCompat;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.LookAngles;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.math.Warp;
import net.night.ipreforged.core.plan.PortalSource;
import net.night.ipreforged.core.plan.ViewPlanner;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.Traversal;
import net.night.ipreforged.mixin.client.LightmapAccess;
import net.night.ipreforged.mixin.client.MinecraftAccessor;
import net.night.ipreforged.portal.PortalEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
//? if =1.21.1 {
import net.minecraft.client.DeltaTracker;
import org.joml.Matrix4fStack;
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import org.joml.Matrix3f;
import net.night.ipreforged.mixin.client.LevelRendererStateAccessor;
*///?}

public final class PortalRenderer {

    private static final ViewPlanner.Settings PLAN = new ViewPlanner.Settings(1, 4, 160, 64, 0.0, 0.0);
    private static final int GL_LEQUAL = 0x0203;

    private static ShaderInstance portalShader;
    private static final int MAX_VIEW_TARGETS = 3;
    private static final List<TextureTarget> VIEW_TARGETS = new ArrayList<>();
    private static TextureTarget viewTarget;
    private static final ViewCamera VIEW_CAMERA = new ViewCamera();
    private static boolean warnedNoShader;
    private static int viewsLastFrame;
    private static boolean loggedFirstView;
    private static boolean loggedFirstCloseUp;
    private static boolean loggedFirstFromBehind;
    private static long closeUps;
    //? if =1.21.1 {
    private static DeltaTracker frameDelta;
    //?}

    private PortalRenderer() {
    }

    public static int viewsLastFrame() {
        return viewsLastFrame;
    }

    public static long closeUpCount() {
        return closeUps;
    }

    public static void setShader(ShaderInstance shader) {
        portalShader = shader;
    }

    //? if =1.21.1 {
    public static void render(Matrix4f viewMatrix, Matrix4f projection, DeltaTracker delta, Frustum frustum) {
        frameDelta = delta;
        renderViews(viewMatrix, projection, delta.getGameTimeDeltaPartialTick(true), frustum);
    }
    //?} else {
    /*public static void render(Matrix4f viewMatrix, Matrix4f projection, float partialTick, Frustum frustum) {
        renderViews(viewMatrix, projection, partialTick, frustum);
    }
    *///?}

    /** Draws the player's level; with a portal between the player and the camera, only what lies beyond that portal. */
    public static void drawLevel(Camera camera, Matrix4f view, Matrix4f projection, Consumer<Matrix4f> level) {
        PortalSnapshot behind = CameraPortal.begin(camera, projection);
        if (behind == null) {
            level.accept(projection);
            return;
        }
        Matrix4f clipped = CameraPortal.clipped(behind, camera, view, projection);
        RenderSystem.setProjectionMatrix(clipped, VertexSorting.DISTANCE_TO_ORIGIN);
        try {
            level.accept(clipped);
        } finally {
            RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        }
    }

    private static void renderViews(Matrix4f viewMatrix, Matrix4f projection, float partialTick, Frustum frustum) {
        DevSmokeTest.checkCameraMatrix(viewMatrix);
        DevSmokeTest.frameDrawn(Minecraft.getInstance());
        if (RenderViews.isRenderingPortalView() || LevelScope.active() || RendererCompat.viewsOff()) {
            return;
        }
        CrossingStats.frame();
        long started = System.nanoTime();
        try {
            drawViews(Minecraft.getInstance().gameRenderer.getMainCamera(), new Matrix4f(viewMatrix), projection, partialTick, frustum);
        } finally {
            long took = System.nanoTime() - started;
            CrossingStats.viewsTook(took);
            Reforged.PROFILER.record("views", took);
        }
    }

    private static void drawViews(Camera camera, Matrix4f viewRotation, Matrix4f projection, float partialTick, Frustum frustum) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (portalShader == null) {
            if (!warnedNoShader) {
                warnedNoShader = true;
                Reforged.LOG.warn("Portal view shader not loaded; portals will not be see-through");
            }
            return;
        }
        String dimension = Convert.dimensionId(mc.level.dimension());
        Vec3D eye = Convert.vec(camera.getPosition());
        PortalSnapshot behind = CameraPortal.current();
        if (behind != null) {
            projection = CameraPortal.projection();
        }
        PortalSnapshot closeUp = behind != null ? null
            : NearPortalView.find(mc.level, mc.player, dimension, eye, projection, viewRotation);
        if (closeUp != null && renderCloseUp(mc, closeUp, camera, viewRotation, projection, partialTick)) {
            return;
        }
        ViewPlanner.Plan plan = ViewPlanner.plan(dimension, eye,
            box -> frustum == null || frustum.isVisible(Convert.box(box)),
            source(mc), PLAN,
            p -> !p.targetDimension().equals(dimension) && !p.hasFlag(PortalFlags.MIRROR)
                && (behind == null || behind.plane().signedDistance(p.frame().origin()) > Traversal.SURFACE_TOLERANCE));
        viewsLastFrame = 0;
        if (plan.roots().isEmpty() && behind == null) {
            return;
        }
        ensureTarget(mc);
        SharedCulling.elect(plan.roots());
        for (ViewPlanner.Node node : plan.roots()) {
            PortalSnapshot portal = node.portal();
            RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
            float open = PortalOpenAnimation.openness(portal, world);
            if (world == null) {
                continue;
            }
            try {
                renderView(mc, world, portal, camera, viewRotation, projection, partialTick, NearPortalView.clipsAtExit(portal, eye));
                if (open > 0.0F) {
                    composite(portal, camera, viewRotation, projection, open, viewTarget);
                    viewsLastFrame++;
                    if (!loggedFirstView) {
                        loggedFirstView = true;
                        Reforged.LOG.info("First portal view rendered ({} -> {})", dimension, portal.targetDimension());
                    }
                }
            } catch (RuntimeException e) {
                Reforged.LOG.error("Portal view rendering failed", e);
                Reforged.PROFILER.reportError("views", e);
            }
        }
        if (behind != null) {
            drawFromBehind(mc, behind, camera, viewRotation, projection, partialTick);
        }
        restoreMainState(mc, camera, projection);
    }

    /** The camera is behind a portal: that side fills the screen, and what is drawn so far goes into the opening. */
    private static void drawFromBehind(Minecraft mc, PortalSnapshot portal, Camera camera, Matrix4f mainView,
                                       Matrix4f projection, float partialTick) {
        RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
        if (world == null) {
            return;
        }
        world.kit().elect(portal.id(), false);
        try {
            renderView(mc, world, portal, camera, mainView, projection, partialTick, false);
            viewTarget.bindWrite(true);
            composite(portal, camera, mainView, projection, 1.0F, mc.getMainRenderTarget());
            mc.getMainRenderTarget().bindWrite(true);
            fullScreen();
            viewsLastFrame++;
            if (!loggedFirstFromBehind) {
                loggedFirstFromBehind = true;
                Reforged.LOG.info("Drawn from behind a portal (the camera is in {}, the player is not)", portal.targetDimension());
            }
        } catch (RuntimeException e) {
            Reforged.LOG.error("Portal view rendering failed", e);
            Reforged.PROFILER.reportError("views", e);
        }
    }

    private static void restoreMainState(Minecraft mc, Camera camera, Matrix4f projection) {
        mc.getMainRenderTarget().bindWrite(true);
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        mc.getBlockEntityRenderDispatcher().prepare(mc.level, camera, mc.hitResult);
        mc.getEntityRenderDispatcher().prepare(mc.level, camera, mc.crosshairPickEntity);
    }

    private static boolean renderCloseUp(Minecraft mc, PortalSnapshot portal, Camera camera, Matrix4f mainView,
                                         Matrix4f projection, float partialTick) {
        RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
        if (world == null || PortalOpenAnimation.openness(portal, world) < 1.0F) {
            return false;
        }
        ensureTarget(mc);
        world.kit().elect(portal.id(), false);
        try {
            renderView(mc, world, portal, camera, mainView, projection, partialTick, false);
            fullScreen();
            viewsLastFrame = 1;
            closeUps++;
            if (!loggedFirstCloseUp) {
                loggedFirstCloseUp = true;
                Reforged.LOG.info("Portal view drawn over the whole screen (camera in the opening, -> {})", portal.targetDimension());
            }
        } catch (RuntimeException e) {
            Reforged.LOG.error("Portal view rendering failed", e);
            Reforged.PROFILER.reportError("views", e);
        }
        restoreMainState(mc, camera, projection);
        return true;
    }

    private static void fullScreen() {
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.DISTANCE_TO_ORIGIN);
        //? if =1.21.1 {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        //?} else {
        /*PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.setIdentity();
        *///?}
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(() -> portalShader);
        RenderSystem.setShaderTexture(0, viewTarget.getColorTextureId());
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        float[] corners = {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1};
        //? if =1.21.1 {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        for (int i = 0; i < corners.length; i += 2) {
            buffer.addVertex(corners[i], corners[i + 1], 0.0F);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        //?} else {
        /*BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        for (int i = 0; i < corners.length; i += 2) {
            buffer.vertex(corners[i], corners[i + 1], 0.0F).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
        *///?}
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        //? if =1.21.1 {
        modelView.popMatrix();
        //?} else {
        /*modelView.popPose();
        *///?}
        RenderSystem.applyModelViewMatrix();
    }

    private static PortalSource source(Minecraft mc) {
        return (dim, area) -> {
            List<PortalSnapshot> out = new ArrayList<>();
            for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, Convert.box(area))) {
                PortalSnapshot s = portal.snapshot();
                UUID owner = portal.spec() == null ? null : portal.spec().owner();
                if (s != null && (owner == null || owner.equals(mc.player.getUUID()))) {
                    out.add(s);
                }
            }
            return out;
        };
    }

    // VR draws several passes a frame, each into a target of its own size: keep one view target per size.
    private static void ensureTarget(Minecraft mc) {
        RenderTarget main = mc.getMainRenderTarget();
        for (TextureTarget target : VIEW_TARGETS) {
            if (target.width == main.width && target.height == main.height) {
                viewTarget = target;
                return;
            }
        }
        if (VIEW_TARGETS.size() >= MAX_VIEW_TARGETS) {
            VIEW_TARGETS.remove(0).destroyBuffers();
        }
        viewTarget = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        VIEW_TARGETS.add(viewTarget);
    }

    private static void renderView(Minecraft mc, RemoteLevelManager.RemoteWorld world, PortalSnapshot portal, Camera camera,
                                   Matrix4f mainView, Matrix4f projection, float partialTick, boolean clipAtExit) {
        Warp warp = portal.warp();
        Vec3D eye = warp.applyPoint(Convert.vec(camera.getPosition()));

        Quat r = warp.rotationPart(portal.frame().normal());
        Quaternionf portalRotation = new Quaternionf((float) r.x(), (float) r.y(), (float) r.z(), (float) r.w());
        // The camera only knows yaw and pitch. In VR the head also rolls, and Iris moves the view as the player walks:
        // only the level's own matrix has all of that.
        Matrix4f viewRotation = viewThrough(mainView, portalRotation, warp.scale());
        DevSmokeTest.checkAligned(portal, Convert.vec(camera.getPosition()), mainView, eye, viewRotation, projection);
        double[] look = LookAngles.throughWarp(warp, camera.getYRot(), camera.getXRot());
        VIEW_CAMERA.place(world.level(), camera.getEntity(), eye.x(), eye.y(), eye.z(), (float) look[0], (float) look[1], partialTick);

        Vec3D exitNormal = warp.applyDirection(portal.frame().normal());
        Vec3D keep = exitNormal.negate();
        float d = (float) -keep.dot(portal.exitOrigin().sub(eye));
        Matrix4f viewProjection = clipAtExit ? oblique(new Matrix4f(projection),
            CameraPortal.inView(viewRotation, new Vector4f((float) keep.x(), (float) keep.y(), (float) keep.z(), d)))
            : new Matrix4f(projection);

        RenderTarget mainTarget = mc.getMainRenderTarget();
        RenderViews.enter(new ViewInfo(1, portal, portal.targetDimension(), eye, false));
        //? if =1.21.1 {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        //?} else {
        /*PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        Matrix3f mainInverseViewRotation = new Matrix3f(RenderSystem.getInverseViewRotationMatrix());
        *///?}
        LightTexture light = mc.gameRenderer.lightTexture();
        Camera mainCamera = ClientAccess.mainCamera(mc);
        boolean lendCamera = IrisCompat.shaderPackInUse();
        try {
            try (LevelScope scope = world.scope(); ViewerLevel viewer = new ViewerLevel(camera.getEntity(), world.level())) {
                if (lendCamera) {
                    ClientAccess.setMainCamera(mc, VIEW_CAMERA);
                }
                ((MinecraftAccessor) mc).ipreforged$setMainRenderTarget(viewTarget);
                viewTarget.bindWrite(true);
                RenderSystem.depthMask(true);
                ((LightmapAccess) light).ipreforged$setNeedsUpdate(true);
                light.updateLightTexture(partialTick);
                RemoteLevelManager.Kit kit = world.kit();
                // Views have no margin around their frustum, so what is visible has to be found again every frame:
                // otherwise terrain is missing at the edges while the camera moves without turning.
                SharedCulling.enter(!portal.id().equals(kit.leader), true);
                //? if =1.20.1 {
                /*((LevelRendererStateAccessor) world.renderer()).ipreforged$needsFrustumUpdate().set(true);
                *///?}
                //? if =1.21.1 {
                modelView.identity();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.setProjectionMatrix(viewProjection, VertexSorting.DISTANCE_TO_ORIGIN);
                world.renderer().prepareCullFrustum(Convert.vec(eye), viewRotation, projection);
                world.renderer().renderLevel(frameDelta, false, VIEW_CAMERA, mc.gameRenderer, mc.gameRenderer.lightTexture(),
                    viewRotation, viewProjection);
                //?} else {
                /*modelView.setIdentity();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.setProjectionMatrix(viewProjection, VertexSorting.DISTANCE_TO_ORIGIN);
                RenderSystem.setInverseViewRotationMatrix(new Matrix3f(viewRotation).invert());
                PoseStack viewPose = new PoseStack();
                viewPose.last().pose().set(viewRotation);
                viewPose.last().normal().set(viewRotation);
                world.renderer().prepareCullFrustum(viewPose, Convert.vec(eye), projection);
                world.renderer().renderLevel(viewPose, partialTick, Util.getNanos(), false, VIEW_CAMERA, mc.gameRenderer,
                    mc.gameRenderer.lightTexture(), viewProjection);
                *///?}
                if (DevSmokeTest.enabled()) {
                    //? if =1.21.1 {
                    DevSmokeTest.viewDrawn(eye, world.renderer().getSectionStatistics());
                    //?} else {
                    /*DevSmokeTest.viewDrawn(eye, world.renderer().getChunkStatistics());
                    *///?}
                }
            }
        } finally {
            SharedCulling.exit();
            if (lendCamera) {
                ClientAccess.setMainCamera(mc, mainCamera);
            }
            //? if =1.21.1 {
            modelView.popMatrix();
            //?} else {
            /*modelView.popPose();
            RenderSystem.setInverseViewRotationMatrix(mainInverseViewRotation);
            *///?}
            RenderSystem.applyModelViewMatrix();
            ((MinecraftAccessor) mc).ipreforged$setMainRenderTarget(mainTarget);
            RenderViews.exit();
            mainTarget.bindWrite(true);
            ((LightmapAccess) light).ipreforged$setNeedsUpdate(true);
            light.updateLightTexture(partialTick);
        }
    }

    private static void composite(PortalSnapshot portal, Camera camera, Matrix4f viewRotation, Matrix4f projection,
                                  float open, RenderTarget shown) {
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        //? if =1.21.1 {
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(viewRotation);
        //?} else {
        /*PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.last().pose().set(viewRotation);
        *///?}
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(() -> portalShader);
        RenderSystem.setShaderTexture(0, shown.getColorTextureId());
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();

        Vec3 cam = camera.getPosition();
        double[] tris = portal.shape().triangles();
        Rect2D bounds = portal.shape().bounds();
        double cu = (bounds.minU() + bounds.maxU()) / 2.0;
        double cv = (bounds.minV() + bounds.maxV()) / 2.0;
        //? if =1.21.1 {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        //?} else {
        /*BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        *///?}
        for (int i = 0; i < tris.length; i += 2) {
            Vec3D p = portal.frame().toWorld(cu + (tris[i] - cu) * open, cv + (tris[i + 1] - cv) * open, 0);
            float x = (float) (p.x() - cam.x);
            float y = (float) (p.y() - cam.y);
            float z = (float) (p.z() - cam.z);
            //? if =1.21.1 {
            buffer.addVertex(x, y, z);
            //?} else {
            /*buffer.vertex(x, y, z).endVertex();
            *///?}
        }
        boolean clampedAlready = NearPortalView.clampDepth();
        try {
            //? if =1.21.1 {
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            //?} else {
            /*BufferUploader.drawWithShader(buffer.end());
            *///?}
        } finally {
            NearPortalView.unclampDepth(clampedAlready);
        }

        RenderSystem.enableCull();
        //? if =1.21.1 {
        modelView.popMatrix();
        //?} else {
        /*modelView.popPose();
        *///?}
        RenderSystem.applyModelViewMatrix();
    }

    /** The main view turned by a portal. Any shift it has is in blocks of this side, which the far side may scale. */
    private static Matrix4f viewThrough(Matrix4f mainView, Quaternionf portalRotation, double scale) {
        Matrix4f view = new Matrix4f(mainView).rotate(new Quaternionf(portalRotation).conjugate());
        return view.setTranslation(view.m30() * (float) scale, view.m31() * (float) scale, view.m32() * (float) scale);
    }

    static Matrix4f oblique(Matrix4f projection, Vector4f plane) {
        Matrix4f inverse = new Matrix4f(projection).invert();
        Vector4f q = inverse.transform(new Vector4f(Math.signum(plane.x), Math.signum(plane.y), 1.0F, 1.0F));
        float scale = 2.0F / plane.dot(q);
        Vector4f c = new Vector4f(plane).mul(scale);
        projection.setRow(2, new Vector4f(
            c.x - projection.m03(), c.y - projection.m13(), c.z - projection.m23(), c.w - projection.m33()));
        return projection;
    }
}
//?} else {
/*import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//? if >=26.3 {
/^import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.night.ipreforged.mixin.client.RenderPipelinesInvoker;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;
^///?} else {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
//?}
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.api.client.ViewInfo;
import net.night.ipreforged.bridge.ClientAccess;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.client.LevelScope;
import net.night.ipreforged.client.dev.CrossingStats;
import net.night.ipreforged.client.dev.DevSmokeTest;
import net.night.ipreforged.compat.IrisCompat;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.compat.SodiumProjection;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.LookAngles;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.math.Warp;
import net.night.ipreforged.core.plan.PortalSource;
import net.night.ipreforged.core.plan.ViewPlanner;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.Traversal;
import net.night.ipreforged.mixin.client.GameRendererFogAccess;
import net.night.ipreforged.mixin.client.LevelRendererStateAccessor;
import net.night.ipreforged.mixin.client.LightmapAccess;
import net.night.ipreforged.mixin.client.MinecraftAccessor;
import net.night.ipreforged.mixin.client.SectionOcclusionGraphAccess;
import net.night.ipreforged.portal.PortalEntity;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.UUID;

public final class PortalRenderer {

    private static final ViewPlanner.Settings PLAN = new ViewPlanner.Settings(1, 4, 160, 64, 0.0, 0.0);

    //? if >=26.3 {
    /^private static final RenderPipeline COMPOSITE = RenderPipelinesInvoker.ipreforged$register(RenderPipeline.builder()
        .withLocation(Ids.make("pipeline/portal_composite"))
        .withVertexShader(Ids.make("core/renderpearl/portal_composite"))
        .withFragmentShader(Ids.make("core/renderpearl/portal_composite"))
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.POSITION)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(false)
        .build());
    private static final long VERTEX_ALIGNMENT = 16;
    private static final RenderPipeline FULL_SCREEN = RenderPipelinesInvoker.ipreforged$register(RenderPipeline.builder()
        .withLocation(Ids.make("pipeline/portal_full_screen"))
        .withVertexShader(Ids.make("core/renderpearl/portal_fullscreen"))
        .withFragmentShader(Ids.make("core/renderpearl/portal_composite"))
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build());
    ^///?} else {
    private static final RenderPipeline COMPOSITE = RenderPipeline.builder()
        .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
        .withUniform("Projection", UniformType.UNIFORM_BUFFER)
        .withLocation(Ids.make("pipeline/portal_composite"))
        .withVertexShader(Ids.make("core/portal_composite"))
        .withFragmentShader(Ids.make("core/portal_composite"))
        .withSampler("Sampler0")
        .withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLES)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(false)
        .build();
    private static final RenderPipeline FULL_SCREEN = RenderPipeline.builder()
        .withLocation(Ids.make("pipeline/portal_full_screen"))
        .withVertexShader(Ids.make("core/portal_fullscreen"))
        .withFragmentShader(Ids.make("core/portal_composite"))
        .withSampler("Sampler0")
        .withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLES)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build();
    //?}

    public static void registerPipelines() {
    }

    private static final Matrix4f LEVEL_PROJECTION = new Matrix4f();
    private static boolean levelProjectionKnown;
    private static TextureTarget viewTarget;
    private static ProjectionMatrixBuffer viewProjectionBuffer;
    private static ProjectionMatrixBuffer mainProjectionBuffer;
    private static GlobalSettingsUniform viewGlobals;
    private static CrossFrameResourcePool viewResources;
    private static int viewsLastFrame;
    private static boolean loggedFirstView;
    private static Camera lightingCamera;
    private static boolean loggedFirstCloseUp;
    private static boolean loggedFirstFromBehind;
    private static long closeUps;

    private PortalRenderer() {
    }

    public static int viewsLastFrame() {
        return viewsLastFrame;
    }

    public static long closeUpCount() {
        return closeUps;
    }

    public static Camera lightingCamera() {
        return lightingCamera;
    }

    public static void noteLevelProjection(Matrix4f projection) {
        LEVEL_PROJECTION.set(projection);
        levelProjectionKnown = true;
    }

    // Draws the player's level; with a portal between the player and the camera, only what lies beyond that portal.
    public static void drawLevel(Camera camera, CameraRenderState mainState, Runnable level) {
        PortalSnapshot behind = CameraPortal.begin(camera, LEVEL_PROJECTION);
        if (behind == null) {
            level.run();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ensureResources(mc);
        Matrix4f clipped = CameraPortal.clipped(behind, camera, mainState.viewRotationMatrix, LEVEL_PROJECTION);
        GpuBufferSlice savedProjection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType savedType = RenderSystem.getProjectionType();
        Matrix4f savedState = new Matrix4f(mainState.projectionMatrix);
        RenderSystem.setProjectionMatrix(mainProjectionBuffer.getBuffer(clipped), ProjectionType.PERSPECTIVE);
        mainState.projectionMatrix.set(clipped);
        SodiumProjection.Saved lent = SodiumProjection.apply(mc.gameRenderer, clipped);
        try {
            level.run();
        } finally {
            SodiumProjection.restore(lent);
            mainState.projectionMatrix.set(savedState);
            RenderSystem.setProjectionMatrix(savedProjection, savedType);
        }
    }

    public static void render(Camera camera, DeltaTracker delta, CameraRenderState mainState) {
        DevSmokeTest.frameDrawn(Minecraft.getInstance());
        if (RenderViews.isRenderingPortalView() || LevelScope.active() || RendererCompat.viewsOff()) {
            return;
        }
        CrossingStats.frame();
        long started = System.nanoTime();
        try {
            drawViews(camera, delta, mainState);
        } finally {
            long took = System.nanoTime() - started;
            CrossingStats.viewsTook(took);
            Reforged.PROFILER.record("views", took);
        }
    }

    private static void drawViews(Camera camera, DeltaTracker delta, CameraRenderState mainState) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !levelProjectionKnown) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        String dimension = Convert.dimensionId(mc.level.dimension());
        Vec3D eye = Convert.vec(camera.position());
        Matrix4f projection = new Matrix4f(LEVEL_PROJECTION);
        Map<RemoteLevelManager.RemoteWorld, Integer> drawn = new LinkedHashMap<>();
        viewsLastFrame = 0;

        Matrix4f viewRotation = new Matrix4f(mainState.viewRotationMatrix);
        PortalSnapshot behind = CameraPortal.current();
        PortalSnapshot closeUp = behind != null ? null
            : NearPortalView.find(mc.level, mc.player, dimension, eye, projection, viewRotation);
        RemoteLevelManager.RemoteWorld closeUpWorld = closeUp == null ? null : RemoteLevelManager.get(closeUp.targetDimension());
        if (closeUpWorld != null && PortalOpenAnimation.openness(closeUp, closeUpWorld) >= 1.0F) {
            ensureResources(mc);
            TerrainGrids.assign(List.of(closeUp), eye);
            try {
                drawn.put(closeUpWorld, 1);
                renderView(mc, closeUpWorld, closeUpWorld.kit().slot(0), closeUp, camera, viewRotation, projection, delta,
                    partialTick, false);
                fullScreen(mc);
                viewsLastFrame = 1;
                closeUps++;
                if (!loggedFirstCloseUp) {
                    loggedFirstCloseUp = true;
                    Reforged.LOG.info("Portal view drawn over the whole screen (camera in the opening, -> {})",
                        closeUp.targetDimension());
                }
            } catch (RuntimeException e) {
                Reforged.LOG.error("Portal view rendering failed", e);
                Reforged.PROFILER.reportError("views", e);
            }
            endFrame(mc, camera, drawn);
            return;
        }

        Frustum frustum = mainState.cullFrustum;
        ViewPlanner.Plan plan = ViewPlanner.plan(dimension, eye,
            box -> frustum == null || frustum.isVisible(Convert.box(box)),
            source(mc), PLAN,
            p -> !p.targetDimension().equals(dimension) && !p.hasFlag(PortalFlags.MIRROR)
                && (behind == null || behind.plane().signedDistance(p.frame().origin()) > Traversal.SURFACE_TOLERANCE));
        if (plan.roots().isEmpty() && behind == null) {
            return;
        }
        ensureResources(mc);
        List<PortalSnapshot> views = new ArrayList<>(plan.roots().size());
        for (ViewPlanner.Node node : plan.roots()) {
            views.add(node.portal());
        }
        if (behind != null) {
            views.add(behind);
        }
        TerrainGrids.assign(views, eye);
        for (ViewPlanner.Node node : plan.roots()) {
            PortalSnapshot portal = node.portal();
            RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
            float open = PortalOpenAnimation.openness(portal, world);
            if (world == null) {
                continue;
            }
            int slot = drawn.merge(world, 1, Integer::sum) - 1;
            try {
                renderView(mc, world, world.kit().slot(slot), portal, camera, viewRotation, projection, delta, partialTick,
                    NearPortalView.clipsAtExit(portal, eye));
                if (open > 0.0F) {
                    composite(portal, camera, viewRotation, open, viewTarget, ClientAccess.mainTarget(mc));
                    viewsLastFrame++;
                    if (!loggedFirstView) {
                        loggedFirstView = true;
                        Reforged.LOG.info("First portal view rendered ({} -> {})", dimension, portal.targetDimension());
                    }
                }
            } catch (RuntimeException e) {
                Reforged.LOG.error("Portal view rendering failed", e);
                Reforged.PROFILER.reportError("views", e);
            }
        }
        if (behind != null) {
            drawFromBehind(mc, behind, camera, viewRotation, projection, delta, partialTick, drawn);
        }
        endFrame(mc, camera, drawn);
    }

    // The camera is behind a portal: that side fills the screen, and what is drawn so far goes into the opening.
    private static void drawFromBehind(Minecraft mc, PortalSnapshot portal, Camera camera, Matrix4f mainView,
                                       Matrix4f projection, DeltaTracker delta, float partialTick,
                                       Map<RemoteLevelManager.RemoteWorld, Integer> drawn) {
        RemoteLevelManager.RemoteWorld world = RemoteLevelManager.get(portal.targetDimension());
        if (world == null) {
            return;
        }
        int slot = drawn.merge(world, 1, Integer::sum) - 1;
        try {
            renderView(mc, world, world.kit().slot(slot), portal, camera, mainView, projection, delta, partialTick, false);
            composite(portal, camera, mainView, 1.0F, ClientAccess.mainTarget(mc), viewTarget);
            fullScreen(mc);
            viewsLastFrame++;
            if (!loggedFirstFromBehind) {
                loggedFirstFromBehind = true;
                Reforged.LOG.info("Drawn from behind a portal (the camera is in {}, the player is not)", portal.targetDimension());
            }
        } catch (RuntimeException e) {
            Reforged.LOG.error("Portal view rendering failed", e);
            Reforged.PROFILER.reportError("views", e);
        }
    }

    private static PortalSource source(Minecraft mc) {
        return (dim, area) -> {
            List<PortalSnapshot> out = new ArrayList<>();
            for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, Convert.box(area))) {
                PortalSnapshot s = portal.snapshot();
                UUID owner = portal.spec() == null ? null : portal.spec().owner();
                if (s != null && (owner == null || owner.equals(mc.player.getUUID()))) {
                    out.add(s);
                }
            }
            return out;
        };
    }

    private static void ensureResources(Minecraft mc) {
        if (viewProjectionBuffer == null) {
            viewProjectionBuffer = new ProjectionMatrixBuffer("ipreforged portal view");
            mainProjectionBuffer = new ProjectionMatrixBuffer("ipreforged level beyond a portal");
            viewGlobals = new GlobalSettingsUniform();
            viewResources = new CrossFrameResourcePool(3);
        }
        RenderTarget main = ClientAccess.mainTarget(mc);
        if (viewTarget == null) {
            //? if >=26.3 {
            /^viewTarget = new TextureTarget("ipreforged portal view", main.width, main.height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
            ^///?} else {
            viewTarget = new TextureTarget("ipreforged portal view", main.width, main.height, true);
            //?}
        } else if (viewTarget.width != main.width || viewTarget.height != main.height) {
            viewTarget.resize(main.width, main.height);
            RemoteLevelManager.resizeRenderers(main.width, main.height);
        }
    }

    private static void renderView(Minecraft mc, RemoteLevelManager.RemoteWorld world, RemoteLevelManager.ViewSlot slot,
                                   PortalSnapshot portal, Camera camera, Matrix4f mainView, Matrix4f projection, DeltaTracker delta,
                                   float partialTick, boolean clipAtExit) {
        Warp warp = portal.warp();
        Vec3D eye = warp.applyPoint(Convert.vec(camera.position()));

        Quat r = warp.rotationPart(portal.frame().normal());
        Quaternionf portalRotation = new Quaternionf((float) r.x(), (float) r.y(), (float) r.z(), (float) r.w());
        // The camera only knows yaw and pitch. In VR the head also rolls, and Iris moves the view as the player walks:
        // only the level's own matrix has all of that.
        Matrix4f viewRotation = viewThrough(mainView, portalRotation, warp.scale());

        Vec3D exitNormal = warp.applyDirection(portal.frame().normal());
        Vec3D keep = exitNormal.negate();
        float d = (float) -keep.dot(portal.exitOrigin().sub(eye));
        Matrix4f viewProjection = clipAtExit ? oblique(new Matrix4f(projection),
            CameraPortal.inView(viewRotation, new Vector4f((float) keep.x(), (float) keep.y(), (float) keep.z(), d)))
            : new Matrix4f(projection);

        DevSmokeTest.checkAligned(portal, Convert.vec(camera.position()), mainView, eye, viewRotation, projection);
        double[] look = LookAngles.throughWarp(warp, camera.yRot(), camera.xRot());
        ViewCamera viewCamera = slot.camera;
        FogRenderer fog = slot.fog;
        viewCamera.place(portal.id(), world.level(), camera.entity(), delta, eye.x(), eye.y(), eye.z(), (float) look[0],
            (float) look[1], viewRotation, projection);

        RenderTarget mainTarget = ClientAccess.mainTarget(mc);
        GpuBufferSlice savedProjection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType savedProjectionType = RenderSystem.getProjectionType();
        GpuBufferSlice savedFog = RenderSystem.getShaderFog();
        GpuBuffer savedGlobals = RenderSystem.getGlobalSettingsUniform();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        RenderViews.enter(new ViewInfo(1, portal, portal.targetDimension(), eye, false));
        modelView.pushMatrix();
        modelView.identity();
        LightmapAccess lightmaps = (LightmapAccess) mc.gameRenderer;
        Lightmap mainLightmap = lightmaps.ipreforged$lightmap();
        try {
            try (LevelScope scope = world.scope(); ViewerLevel viewer = new ViewerLevel(camera.entity(), world.level())) {
                ClientAccess.setMainTarget(mc, viewTarget);
                RemoteLevelManager.Kit kit = world.kit();
                lightingCamera = viewCamera;
                try {
                    kit.lightExtractor.extract(kit.lightState, partialTick);
                } finally {
                    lightingCamera = null;
                }
                kit.lightmap.render(kit.lightState);
                lightmaps.ipreforged$setLightmap(kit.lightmap);
                //? if >=26.3 {
                /^OptionsRenderState options = mc.gameRenderer.gameRenderState().optionsRenderState;
                viewGlobals.update(mainTarget.width, mainTarget.height, options.glintStrength, world.level().getGameTime(), partialTick,
                    options.menuBackgroundBlurriness, viewCamera.position(), options.textureFiltering == TextureFilteringMethod.RGSS);
                ^///?} else {
                OptionsRenderState options = mc.gameRenderer.getGameRenderState().optionsRenderState;
                viewGlobals.update(mainTarget.width, mainTarget.height, options.glintStrength, world.level().getGameTime(), delta,
                    options.menuBackgroundBlurriness, viewCamera.position(), options.textureFiltering == TextureFilteringMethod.RGSS);
                //?}
                RenderSystem.setProjectionMatrix(viewProjectionBuffer.getBuffer(viewProjection), ProjectionType.PERSPECTIVE);

                LevelRenderer renderer = world.renderer();
                LevelRenderState state = ((LevelRendererStateAccessor) renderer).ipreforged$levelRenderState();
                CameraRenderState cameraState = state.cameraRenderState;
                FogData viewFog = fog.setupFog(viewCamera, mc.options.getEffectiveRenderDistance(), delta, 0.0F, world.level());
                fog.updateBuffer(viewFog);
                GameRendererFogAccess fogs = (GameRendererFogAccess) mc.gameRenderer;
                FogRenderer mainFog = fogs.ipreforged$fogRenderer();
                fogs.ipreforged$setFogRenderer(fog);
                SodiumProjection.Saved lentProjection = SodiumProjection.apply(mc.gameRenderer, viewProjection);
                Camera mainCamera = ClientAccess.mainCamera(mc);
                boolean lendCamera = IrisCompat.shaderPackInUse();
                if (lendCamera) {
                    ClientAccess.setMainCamera(mc, viewCamera);
                }
                TerrainGrid grid = TerrainGrids.enter(world, portal.id());
                try {
                    // Views have no margin around their frustum, so what is visible has to be found again every frame:
                    // otherwise terrain is missing at the edges while the camera moves without turning.
                    //? if >=26.3 {
                    /^((SectionOcclusionGraphAccess) renderer.sectionOcclusionGraph()).ipreforged$needsFrustumUpdate().set(true);
                    ^///?} else {
                    ((SectionOcclusionGraphAccess) renderer.getSectionOcclusionGraph()).ipreforged$needsFrustumUpdate().set(true);
                    //?}
                    SharedCulling.enter(!portal.id().equals(grid.leader), false);
                    //? if >=26.3 {
                    /^viewCamera.extractRenderState(cameraState, delta);
                    cameraState.cullFrustum.set(viewCamera.getCullFrustum());
                    cameraState.projectionMatrix.set(viewProjection);
                    cameraState.fogType = viewCamera.getFluidInCamera();
                    cameraState.fogData = viewFog;
                    world.kit().extractor.extract(delta, viewCamera, partialTick);
                    renderer.render(viewResources, false, cameraState, fog.getBuffer(FogRenderer.FogMode.WORLD), viewFog.color,
                        true, false);
                    renderer.endFrame();
                    ^///?} else {
                    renderer.update(viewCamera);
                    viewCamera.extractRenderState(cameraState, partialTick);
                    cameraState.cullFrustum.set(viewCamera.getCullFrustum());
                    cameraState.projectionMatrix.set(viewProjection);
                    cameraState.fogType = viewCamera.getFluidInCamera();
                    cameraState.fogData = viewFog;
                    renderer.extractLevel(delta, viewCamera, partialTick);
                    renderer.renderLevel(viewResources, delta, false, cameraState, viewRotation,
                        fog.getBuffer(FogRenderer.FogMode.WORLD), viewFog.color, true, state.chunkSectionsToRender);
                    renderer.endFrame();
                    //?}
                    if (DevSmokeTest.enabled()) {
                        //? if >=26.3 {
                        /^DevSmokeTest.viewDrawn(eye, world.kit().extractor.sectionStatistics() + ", grid " + TerrainGrids.index(world, grid));
                        ^///?} else {
                        DevSmokeTest.viewDrawn(eye, renderer.getSectionStatistics() + ", grid " + TerrainGrids.index(world, grid));
                        //?}
                    }
                } finally {
                    SharedCulling.exit();
                    TerrainGrids.exit(world);
                    if (lendCamera) {
                        ClientAccess.setMainCamera(mc, mainCamera);
                    }
                    SodiumProjection.restore(lentProjection);
                    fogs.ipreforged$setFogRenderer(mainFog);
                }
            }
        } finally {
            lightmaps.ipreforged$setLightmap(mainLightmap);
            modelView.popMatrix();
            ClientAccess.setMainTarget(mc, mainTarget);
            RenderViews.exit();
            RenderSystem.setProjectionMatrix(savedProjection, savedProjectionType);
            RenderSystem.setShaderFog(savedFog);
            RenderSystem.setGlobalSettingsUniform(savedGlobals);
        }
    }

    //? if >=26.3 {
    /^private static void composite(PortalSnapshot portal, Camera camera, Matrix4f viewRotation, float open,
                                  RenderTarget shown, RenderTarget into) {
        Vec3 cam = camera.position();
        double[] tris = portal.shape().triangles();
        Rect2D bounds = portal.shape().bounds();
        double cu = (bounds.minU() + bounds.maxU()) / 2.0;
        double cv = (bounds.minV() + bounds.maxV()) / 2.0;
        int vertexCount = tris.length / 2;
        ByteBuffer vertexData = MemoryUtil.memAlloc(vertexCount * DefaultVertexFormat.POSITION.getVertexSize()).order(ByteOrder.nativeOrder());
        try {
            for (int i = 0; i < tris.length; i += 2) {
                Vec3D p = portal.frame().toWorld(cu + (tris[i] - cu) * open, cv + (tris[i + 1] - cv) * open, 0);
                vertexData.putFloat((float) (p.x() - cam.x)).putFloat((float) (p.y() - cam.y)).putFloat((float) (p.z() - cam.z));
            }
            vertexData.flip();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(vertexData, VERTEX_ALIGNMENT, GpuBuffer.USAGE_VERTEX);
            GpuBufferSlice transform = RenderSystem.getDynamicUniforms()
                .writeTransform(viewRotation, new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());
            boolean clampedAlready = NearPortalView.clampDepth();
            try (RenderPass pass = encoder.createRenderPass(() -> "ipreforged portal view",
                into.getColorTextureView(), Optional.empty(), into.getDepthTextureView(), OptionalDouble.empty())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(COMPOSITE));
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transform);
                pass.setUniform("Sampler0", shown.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.setVertexBuffer(0, vertices);
                pass.draw(vertexCount, 1, 0, 0);
            } finally {
                NearPortalView.unclampDepth(clampedAlready);
            }
        } finally {
            MemoryUtil.memFree(vertexData);
        }
    }

    private static void fullScreen(Minecraft mc) {
        RenderTarget main = ClientAccess.mainTarget(mc);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "ipreforged portal close-up",
            main.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(FULL_SCREEN));
            pass.setUniform("Sampler0", viewTarget.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(3, 1, 0, 0);
        }
    }
    ^///?} else {
    private static void composite(PortalSnapshot portal, Camera camera, Matrix4f viewRotation, float open,
                                  RenderTarget shown, RenderTarget into) {
        Vec3 cam = camera.position();
        double[] tris = portal.shape().triangles();
        Rect2D bounds = portal.shape().bounds();
        double cu = (bounds.minU() + bounds.maxU()) / 2.0;
        double cv = (bounds.minV() + bounds.maxV()) / 2.0;
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        for (int i = 0; i < tris.length; i += 2) {
            Vec3D p = portal.frame().toWorld(cu + (tris[i] - cu) * open, cv + (tris[i + 1] - cv) * open, 0);
            buffer.addVertex((float) (p.x() - cam.x), (float) (p.y() - cam.y), (float) (p.z() - cam.z));
        }
        try (MeshData mesh = buffer.buildOrThrow()) {
            GpuBuffer vertices = DefaultVertexFormat.POSITION.uploadImmediateVertexBuffer(mesh.vertexBuffer());
            GpuBufferSlice transform = RenderSystem.getDynamicUniforms()
                .writeTransform(viewRotation, new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());
            boolean clampedAlready = NearPortalView.clampDepth();
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "ipreforged portal view",
                into.getColorTextureView(), OptionalInt.empty(), into.getDepthTextureView(), OptionalDouble.empty())) {
                pass.setPipeline(COMPOSITE);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transform);
                pass.bindTexture("Sampler0", shown.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.setVertexBuffer(0, vertices);
                pass.draw(0, mesh.drawState().vertexCount());
            } finally {
                NearPortalView.unclampDepth(clampedAlready);
            }
        }
    }

    private static void fullScreen(Minecraft mc) {
        float[] corners = {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1};
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        for (int i = 0; i < corners.length; i += 2) {
            buffer.addVertex(corners[i], corners[i + 1], 0.0F);
        }
        try (MeshData mesh = buffer.buildOrThrow()) {
            GpuBuffer vertices = DefaultVertexFormat.POSITION.uploadImmediateVertexBuffer(mesh.vertexBuffer());
            RenderTarget main = ClientAccess.mainTarget(mc);
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "ipreforged portal close-up",
                main.getColorTextureView(), OptionalInt.empty())) {
                pass.setPipeline(FULL_SCREEN);
                pass.bindTexture("Sampler0", viewTarget.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.setVertexBuffer(0, vertices);
                pass.draw(0, mesh.drawState().vertexCount());
            }
        }
    }
    //?}

    private static void endFrame(Minecraft mc, Camera camera, Map<RemoteLevelManager.RemoteWorld, Integer> drawn) {
        drawn.forEach((world, views) -> {
            for (int i = 0; i < views; i++) {
                world.kit().slot(i).fog.endFrame();
            }
        });
        if (viewResources != null && !drawn.isEmpty()) {
            viewResources.endFrame();
        }
        mc.getBlockEntityRenderDispatcher().prepare(camera.position());
        mc.getEntityRenderDispatcher().prepare(camera, mc.crosshairPickEntity);
    }

    // The main view turned by a portal. Any shift it has is in blocks of this side, which the far side may scale.
    private static Matrix4f viewThrough(Matrix4f mainView, Quaternionf portalRotation, double scale) {
        Matrix4f view = new Matrix4f(mainView).rotate(new Quaternionf(portalRotation).conjugate());
        return view.setTranslation(view.m30() * (float) scale, view.m31() * (float) scale, view.m32() * (float) scale);
    }

    static Matrix4f oblique(Matrix4f projection, Vector4f plane) {
        boolean zeroToOne = depthZeroToOne();
        boolean reversed = ndcDepth(projection, 1.0F) > ndcDepth(projection, 100.0F);
        float farNdc = reversed ? (zeroToOne ? 0.0F : -1.0F) : 1.0F;
        Matrix4f inverse = new Matrix4f(projection).invert();
        Vector4f q = inverse.transform(new Vector4f(Math.signum(plane.x), Math.signum(plane.y), farNdc, 1.0F));
        float scale = (zeroToOne ? 1.0F : 2.0F) / plane.dot(q);
        Vector4f c = new Vector4f(plane).mul(scale);
        Vector4f w = new Vector4f(projection.m03(), projection.m13(), projection.m23(), projection.m33());
        Vector4f depthRow;
        if (reversed) {
            depthRow = new Vector4f(w).sub(c);
        } else if (zeroToOne) {
            depthRow = c;
        } else {
            depthRow = new Vector4f(c).sub(w);
        }
        projection.setRow(2, depthRow);
        return projection;
    }

    private static float ndcDepth(Matrix4f projection, float distance) {
        Vector4f p = projection.transform(new Vector4f(0.0F, 0.0F, -distance, 1.0F));
        return p.z / p.w;
    }

    private static boolean depthZeroToOne() {
        //? if >=26.3 {
        /^return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        ^///?} else {
        return false;
        //?}
    }
}
*///?}
