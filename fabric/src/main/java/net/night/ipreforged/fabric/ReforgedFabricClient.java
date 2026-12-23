package net.night.ipreforged.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.night.ipreforged.Reforged;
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
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.client.view.PortalRenderer;
//?}

public final class ReforgedFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Reforged.initClient();
        EntityRendererRegistry.register(ReforgedContent.portalType(), PortalEntityRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientHooks.onClientTickEnd());

        //? if >=1.21 {
        ClientPlayNetworking.registerGlobalReceiver(RemoteLevelPayload.TYPE, (payload, context) -> RemoteLevelManager.onRemoteLevel(payload));
        ClientPlayNetworking.registerGlobalReceiver(RemotePacketPayload.TYPE, (payload, context) -> RemoteLevelManager.onRemotePacket(payload));
        ClientPlayNetworking.registerGlobalReceiver(TravelPayload.TYPE, (payload, context) -> RemoteLevelManager.onTravel(payload));
        ClientPlayNetworking.registerGlobalReceiver(RpcPayload.TO_CLIENT, (payload, context) -> ClientRpc.onCall(payload));
        //?} else {
        /*ClientPlayNetworking.registerGlobalReceiver(RemoteLevelPayload.ID, (client, handler, buf, sender) -> {
            RemoteLevelPayload payload = RemoteLevelPayload.read(buf);
            client.execute(() -> RemoteLevelManager.onRemoteLevel(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(RemotePacketPayload.ID, (client, handler, buf, sender) -> {
            RemotePacketPayload payload = RemotePacketPayload.read(buf);
            client.execute(() -> RemoteLevelManager.onRemotePacket(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(TravelPayload.ID, (client, handler, buf, sender) -> {
            TravelPayload payload = TravelPayload.read(buf);
            client.execute(() -> RemoteLevelManager.onTravel(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(RpcPayload.TO_CLIENT_ID, (client, handler, buf, sender) -> {
            RpcPayload payload = RpcPayload.read(buf, true);
            client.execute(() -> ClientRpc.onCall(payload));
        });
        *///?}

        //? if <1.21.2 {
        CoreShaderRegistrationCallback.EVENT.register(registry ->
            registry.register(Ids.make("portal_view"), DefaultVertexFormat.POSITION, PortalRenderer::setShader));
        //? if =1.21.1 {
        WorldRenderEvents.END.register(ctx -> PortalRenderer.render(ctx.positionMatrix(), ctx.projectionMatrix(),
            ctx.tickCounter(), ctx.frustum()));
        //?} else {
        /*WorldRenderEvents.END.register(ctx -> PortalRenderer.render(ctx.matrixStack().last().pose(),
            ctx.projectionMatrix(), ctx.tickDelta(), ctx.frustum()));
        *///?}
        //?}
    }
}
