package net.night.ipreforged.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.net.RpcPayload;
import net.night.ipreforged.net.CrossingPayload;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.rpc.RpcHandler;
import net.night.ipreforged.server.ServerHooks;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
*///?} else {
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
//?}
//? if >=1.21 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.net.TravelPayload;
//?}
//? if >=1.21.2 {
/*import net.minecraft.server.level.TicketType;
import net.night.ipreforged.server.RemoteViews;
*///?}

public final class ReforgedFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Reforged.init();

        EntityType<PortalEntity> portal = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Ids.make(ReforgedContent.PORTAL), ReforgedContent.createPortalType());
        ReforgedContent.bindPortalType(() -> portal);
        Block portalLight = Registry.register(BuiltInRegistries.BLOCK,
            Ids.make(ReforgedContent.PORTAL_LIGHT), ReforgedContent.createPortalLight());
        ReforgedContent.bindPortalLight(() -> portalLight);
        Block portalHelper = Registry.register(BuiltInRegistries.BLOCK,
            Ids.make(ReforgedContent.PORTAL_HELPER), ReforgedContent.createPortalHelper());
        Item[] helperItem = new Item[1];
        ReforgedContent.bindPortalHelper(() -> portalHelper, () -> helperItem[0]);
        helperItem[0] = Registry.register(BuiltInRegistries.ITEM,
            Ids.make(ReforgedContent.PORTAL_HELPER), ReforgedContent.createPortalHelperItem());
        //? if >=26.1 {
        /*CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .register(output -> output.accept(ReforgedContent.portalHelperItem()));
        *///?} else {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .register(entries -> entries.accept(ReforgedContent.portalHelperItem()));
        //?}

        //? if >=1.21.2 {
        /*PayloadTypeRegistry.clientboundPlay().register(RemoteLevelPayload.TYPE, RemoteLevelPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RemotePacketPayload.TYPE, RemotePacketPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TravelPayload.TYPE, TravelPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(CrossingPayload.TYPE, CrossingPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RpcPayload.TO_CLIENT, RpcPayload.TO_CLIENT_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RpcPayload.TO_SERVER, RpcPayload.TO_SERVER_CODEC);
        TicketType viewTicket = Registry.register(BuiltInRegistries.TICKET_TYPE, Ids.make("portal_view"),
            new TicketType(60L, TicketType.FLAG_LOADING));
        TicketType activeTicket = Registry.register(BuiltInRegistries.TICKET_TYPE, Ids.make("portal_view_active"),
            new TicketType(60L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));
        RemoteViews.bindTicketTypes(() -> viewTicket, () -> activeTicket);
        *///?} elif =1.21.1 {
        PayloadTypeRegistry.playS2C().register(RemoteLevelPayload.TYPE, RemoteLevelPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RemotePacketPayload.TYPE, RemotePacketPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TravelPayload.TYPE, TravelPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CrossingPayload.TYPE, CrossingPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RpcPayload.TO_CLIENT, RpcPayload.TO_CLIENT_CODEC);
        PayloadTypeRegistry.playC2S().register(RpcPayload.TO_SERVER, RpcPayload.TO_SERVER_CODEC);
        //?}

        //? if >=1.21 {
        ServerPlayNetworking.registerGlobalReceiver(CrossingPayload.TYPE,
            (payload, context) -> ServerHooks.onCrossing(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(RpcPayload.TO_SERVER,
            (payload, context) -> RpcHandler.onServerCall(context.player(), payload));
        //?} else {
        /*ServerPlayNetworking.registerGlobalReceiver(CrossingPayload.ID, (server, player, handler, buf, sender) -> {
            CrossingPayload payload = CrossingPayload.read(buf);
            server.execute(() -> ServerHooks.onCrossing(player, payload));
        });
        ServerPlayNetworking.registerGlobalReceiver(RpcPayload.TO_SERVER_ID, (server, player, handler, buf, sender) -> {
            RpcPayload payload = RpcPayload.read(buf, false);
            server.execute(() -> RpcHandler.onServerCall(player, payload));
        });
        *///?}

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            ServerHooks.onRegisterCommands(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(ServerHooks::onServerTickEnd);
        ServerLifecycleEvents.SERVER_STOPPED.register(ServerHooks::onServerStopped);
    }
}
