package net.night.ipreforged.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.event.EventNetworkChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.net.RpcPayload;
import net.night.ipreforged.net.CrossingPayload;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.net.TravelPayload;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.rpc.RpcHandler;
import net.night.ipreforged.server.ServerHooks;

@Mod(Reforged.MOD_ID)
public final class ReforgedForge {

    public static final EventNetworkChannel REMOTE_LEVEL = rawChannel(RemoteLevelPayload.ID);
    public static final EventNetworkChannel REMOTE_PACKET = rawChannel(RemotePacketPayload.ID);
    public static final EventNetworkChannel TRAVEL = rawChannel(TravelPayload.ID);
    public static final EventNetworkChannel CROSSING = rawChannel(CrossingPayload.ID);
    public static final EventNetworkChannel CALL_TO_CLIENT = rawChannel(RpcPayload.TO_CLIENT_ID);
    public static final EventNetworkChannel CALL_TO_SERVER = rawChannel(RpcPayload.TO_SERVER_ID);

    private static EventNetworkChannel rawChannel(net.minecraft.resources.ResourceLocation id) {
        return NetworkRegistry.newEventChannel(id, () -> "1",
            NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1"));
    }

    public ReforgedForge() {
        Reforged.init();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        DeferredRegister<EntityType<?>> entities = DeferredRegister.create(Registries.ENTITY_TYPE, Reforged.MOD_ID);
        RegistryObject<EntityType<PortalEntity>> portal =
            entities.register(ReforgedContent.PORTAL, ReforgedContent::createPortalType);
        entities.register(modBus);
        ReforgedContent.bindPortalType(portal);
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, Reforged.MOD_ID);
        RegistryObject<Block> portalLight = blocks.register(ReforgedContent.PORTAL_LIGHT, ReforgedContent::createPortalLight);
        RegistryObject<Block> portalHelper = blocks.register(ReforgedContent.PORTAL_HELPER, ReforgedContent::createPortalHelper);
        blocks.register(modBus);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, Reforged.MOD_ID);
        RegistryObject<Item> helperItem = items.register(ReforgedContent.PORTAL_HELPER, ReforgedContent::createPortalHelperItem);
        items.register(modBus);
        ReforgedContent.bindPortalHelper(portalHelper, helperItem);
        modBus.addListener(EventPriority.NORMAL, false, BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(ReforgedContent.portalHelperItem());
            }
        });
        ReforgedContent.bindPortalLight(portalLight);

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(EventPriority.NORMAL, false, RegisterCommandsEvent.class,
            e -> ServerHooks.onRegisterCommands(e.getDispatcher()));
        forgeBus.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.class, e -> {
            if (e.phase == TickEvent.Phase.END) {
                ServerHooks.onServerTickEnd(e.getServer());
            }
        });
        forgeBus.addListener(EventPriority.NORMAL, false, ServerStoppedEvent.class,
            e -> ServerHooks.onServerStopped(e.getServer()));
        CROSSING.addListener(ReforgedForge::onCrossing);
        CALL_TO_SERVER.addListener(ReforgedForge::onCall);

        if (FMLEnvironment.dist.isClient()) {
            Reforged.initClient();
            ReforgedForgeClient.init(modBus);
        }
    }

    private static void onCrossing(NetworkEvent.ClientCustomPayloadEvent e) {
        NetworkEvent.Context context = e.getSource().get();
        ServerPlayer player = context.getSender();
        CrossingPayload payload = CrossingPayload.read(e.getPayload());
        if (player != null) {
            context.enqueueWork(() -> ServerHooks.onCrossing(player, payload));
        }
        context.setPacketHandled(true);
    }

    private static void onCall(NetworkEvent.ClientCustomPayloadEvent e) {
        NetworkEvent.Context context = e.getSource().get();
        ServerPlayer player = context.getSender();
        RpcPayload payload = RpcPayload.read(e.getPayload(), false);
        if (player != null) {
            context.enqueueWork(() -> RpcHandler.onServerCall(player, payload));
        }
        context.setPacketHandled(true);
    }
}
