package net.night.ipreforged.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.night.ipreforged.client.ClientRpc;
import net.night.ipreforged.client.ClientHooks;
import net.night.ipreforged.client.view.PortalEntityRenderer;
import net.night.ipreforged.client.view.RemoteLevelManager;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.net.RpcPayload;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.net.TravelPayload;
//? if <1.21.2 {
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.client.view.PortalRenderer;

import java.io.IOException;
//?}

final class ReforgedNeoForgeClient {

    private ReforgedNeoForgeClient() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
            e -> e.registerEntityRenderer(ReforgedContent.portalType(), PortalEntityRenderer::new));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> ClientHooks.onClientTickEnd());

        //? if <1.21.2 {
        modBus.addListener(RegisterShadersEvent.class, e -> {
            try {
                e.registerShader(new ShaderInstance(e.getResourceProvider(), Ids.make("portal_view"), DefaultVertexFormat.POSITION),
                    PortalRenderer::setShader);
            } catch (IOException ex) {
                Reforged.LOG.error("Could not load the portal view shader", ex);
            }
        });
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, e -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                PortalRenderer.render(e.getModelViewMatrix(), e.getProjectionMatrix(), e.getPartialTick(), e.getFrustum());
            }
        });
        //?}
    }

    static void onRemoteLevel(RemoteLevelPayload payload) {
        RemoteLevelManager.onRemoteLevel(payload);
    }

    static void onRemotePacket(RemotePacketPayload payload) {
        RemoteLevelManager.onRemotePacket(payload);
    }

    static void onTravel(TravelPayload payload) {
        RemoteLevelManager.onTravel(payload);
    }

    static void onCall(RpcPayload payload) {
        ClientRpc.onCall(payload);
    }
}
