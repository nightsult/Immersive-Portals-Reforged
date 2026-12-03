package net.night.ipreforged.client.view;

//? if >=1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;

public class PortalEntityRenderer extends EntityRenderer<PortalEntity, PortalEntityRenderer.State> {

    public static class State extends EntityRenderState {
        PortalSnapshot surface;
    }

    public PortalEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PortalEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.surface = PortalSurface.shownFor(entity);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.surface != null) {
            PortalSnapshot surface = state.surface;
            double x = state.x;
            double y = state.y;
            double z = state.z;
            int light = state.lightCoords;
            TextureAtlasSprite sprite = PortalSurface.sprite();
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS),
                (pose, consumer) -> PortalSurface.emit(surface, x, y, z, sprite, (px, py, pz, u, v) -> vertex(pose, consumer, px, py, pz, u, v, light)));
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, float u, float v, int light) {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
*///?} else {
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;

public class PortalEntityRenderer extends EntityRenderer<PortalEntity> {

    public PortalEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PortalEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        PortalSnapshot surface = PortalSurface.shownFor(entity);
        if (surface != null) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
            PoseStack.Pose pose = poseStack.last();
            PortalSurface.emit(surface, entity.getX(), entity.getY(), entity.getZ(), PortalSurface.sprite(),
                (x, y, z, u, v) -> vertex(pose, consumer, x, y, z, u, v, light));
        }
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PortalEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, float u, float v, int light) {
        //? if =1.21.1 {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        //?} else {
        /*consumer.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
        *///?}
    }
}
//?}
