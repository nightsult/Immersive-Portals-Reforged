package net.night.ipreforged.neoforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.net.RpcPayload;
import net.night.ipreforged.net.CrossingPayload;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.net.TravelPayload;
import net.night.ipreforged.platform.neoforge.PlatformsImpl;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.rpc.RpcHandler;
import net.night.ipreforged.server.RemoteViews;
import net.night.ipreforged.server.ServerHooks;
//? if >=1.21.2 {
/*import net.minecraft.server.level.TicketType;
*///?} else {
import net.neoforged.neoforge.network.bundle.PacketAndPayloadAcceptor;
//?}

@Mod(Reforged.MOD_ID)
public final class ReforgedNeoForge {

    public ReforgedNeoForge(IEventBus modBus, ModContainer container, Dist dist) {
        PlatformsImpl.bootstrap(dist);
        Reforged.init();

        DeferredRegister<EntityType<?>> entities = DeferredRegister.create(Registries.ENTITY_TYPE, Reforged.MOD_ID);
        DeferredHolder<EntityType<?>, EntityType<PortalEntity>> portal =
            entities.register(ReforgedContent.PORTAL, ReforgedContent::createPortalType);
        entities.register(modBus);
        ReforgedContent.bindPortalType(portal);
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, Reforged.MOD_ID);
        DeferredHolder<Block, Block> portalLight = blocks.register(ReforgedContent.PORTAL_LIGHT, ReforgedContent::createPortalLight);
        DeferredHolder<Block, Block> portalHelper = blocks.register(ReforgedContent.PORTAL_HELPER, ReforgedContent::createPortalHelper);
        blocks.register(modBus);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, Reforged.MOD_ID);
        DeferredHolder<Item, Item> helperItem = items.register(ReforgedContent.PORTAL_HELPER, ReforgedContent::createPortalHelperItem);
        items.register(modBus);
        ReforgedContent.bindPortalHelper(portalHelper, helperItem);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(ReforgedContent.portalHelperItem());
            }
        });
        ReforgedContent.bindPortalLight(portalLight);

        //? if >=1.21.2 {
        /*DeferredRegister<TicketType> tickets = DeferredRegister.create(Registries.TICKET_TYPE, Reforged.MOD_ID);
        DeferredHolder<TicketType, TicketType> viewTicket =
            tickets.register("portal_view", () -> new TicketType(60L, TicketType.FLAG_LOADING));
        DeferredHolder<TicketType, TicketType> activeTicket = tickets.register("portal_view_active",
            () -> new TicketType(60L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));
        tickets.register(modBus);
        RemoteViews.bindTicketTypes(viewTicket, activeTicket);
        *///?} else {
        RemoteViews.bindPairing((entity, player, out) -> entity.sendPairingData(player, new PacketAndPayloadAcceptor<>(out::accept)));
        //?}

        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> {
            PayloadRegistrar registrar = e.registrar("1").executesOn(HandlerThread.MAIN);
            registrar.playToClient(RemoteLevelPayload.TYPE, RemoteLevelPayload.CODEC,
                (payload, context) -> ReforgedNeoForgeClient.onRemoteLevel(payload));
            registrar.playToClient(RemotePacketPayload.TYPE, RemotePacketPayload.CODEC,
                (payload, context) -> ReforgedNeoForgeClient.onRemotePacket(payload));
            registrar.playToClient(TravelPayload.TYPE, TravelPayload.CODEC,
                (payload, context) -> ReforgedNeoForgeClient.onTravel(payload));
            registrar.playToServer(CrossingPayload.TYPE, CrossingPayload.CODEC,
                (payload, context) -> ServerHooks.onCrossing((ServerPlayer) context.player(), payload));
            registrar.playToClient(RpcPayload.TO_CLIENT, RpcPayload.TO_CLIENT_CODEC,
                (payload, context) -> ReforgedNeoForgeClient.onCall(payload));
            registrar.playToServer(RpcPayload.TO_SERVER, RpcPayload.TO_SERVER_CODEC,
                (payload, context) -> RpcHandler.onServerCall((ServerPlayer) context.player(), payload));
        });

        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> ServerHooks.onRegisterCommands(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> ServerHooks.onServerTickEnd(e.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, e -> ServerHooks.onServerStopped(e.getServer()));

        if (dist.isClient()) {
            Reforged.initClient();
            ReforgedNeoForgeClient.init(modBus);
        }
    }
}
