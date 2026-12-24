package net.night.ipreforged.forge;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkEvent;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.client.RenderViews;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.client.ClientRpc;
import net.night.ipreforged.client.ClientHooks;
import net.night.ipreforged.client.view.PortalEntityRenderer;
import net.night.ipreforged.client.view.RemoteLevelManager;
import net.night.ipreforged.client.view.PortalRenderer;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.net.RpcPayload;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.net.TravelPayload;
import org.joml.Matrix4f;

import java.io.IOException;

final class ReforgedForgeClient {

    private static final Matrix4f CAMERA_POSE = new Matrix4f();

    private ReforgedForgeClient() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener(EventPriority.NORMAL, false, EntityRenderersEvent.RegisterRenderers.class,
            e -> e.registerEntityRenderer(ReforgedContent.portalType(), PortalEntityRenderer::new));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, e -> {
            if (e.phase == TickEvent.Phase.END) {
                ClientHooks.onClientTickEnd();
            }
        });

        ReforgedForge.REMOTE_LEVEL.addListener(ReforgedForgeClient::onRemoteLevel);
        ReforgedForge.REMOTE_PACKET.addListener(ReforgedForgeClient::onRemotePacket);
        ReforgedForge.TRAVEL.addListener(ReforgedForgeClient::onTravel);
        ReforgedForge.CALL_TO_CLIENT.addListener(ReforgedForgeClient::onCall);
        modBus.addListener(EventPriority.NORMAL, false, RegisterShadersEvent.class, e -> {
            try {
                e.registerShader(new ShaderInstance(e.getResourceProvider(), Ids.make("portal_view"), DefaultVertexFormat.POSITION),
                    PortalRenderer::setShader);
            } catch (IOException ex) {
                Reforged.LOG.error("Could not load the portal view shader", ex);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, RenderLevelStageEvent.class, e -> {
            // After the level, the event carries the projection's pose instead of the camera's.
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && !RenderViews.isRenderingPortalView()) {
                CAMERA_POSE.set(e.getPoseStack().last().pose());
            } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                PortalRenderer.render(CAMERA_POSE, e.getProjectionMatrix(), e.getPartialTick(), e.getFrustum());
            }
        });
    }

    private static void onRemoteLevel(NetworkEvent.ServerCustomPayloadEvent e) {
        NetworkEvent.Context context = e.getSource().get();
        RemoteLevelPayload payload = RemoteLevelPayload.read(e.getPayload());
        context.enqueueWork(() -> RemoteLevelManager.onRemoteLevel(payload));
        context.setPacketHandled(true);
    }

    private static void onRemotePacket(NetworkEvent.ServerCustomPayloadEvent e) {
        NetworkEvent.Context context = e.getSource().get();
        RemotePacketPayload payload = RemotePacketPayload.read(e.getPayload());
        context.enqueueWork(() -> RemoteLevelManager.onRemotePacket(payload));
        context.setPacketHandled(true);
    }

    private static void onTravel(NetworkEvent.ServerCustomPayloadEvent e) {
        NetworkEvent.Context context = e.getSource().get();
        TravelPayload payload = TravelPayload.read(e.getPayload());
        context.enqueueWork(() -> RemoteLevelManager.onTravel(payload));
        context.setPacketHandled(true);
    }

    private static void onCall(NetworkEvent.ServerCustomPayloadEvent e) {
        NetworkEvent.Context context = e.getSource().get();
        RpcPayload payload = RpcPayload.read(e.getPayload(), true);
        context.enqueueWork(() -> ClientRpc.onCall(payload));
        context.setPacketHandled(true);
    }
}
