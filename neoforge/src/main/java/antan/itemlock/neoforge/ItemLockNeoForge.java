package antan.itemlock.neoforge;

import antan.itemlock.ItemLock;
import antan.itemlock.api.ItemLockApi;
import antan.itemlock.command.ItemLockCommand;
import antan.itemlock.neoforge.client.ClientPayloadHandlers;
import antan.itemlock.network.ActionPayload;
import antan.itemlock.network.HelloPayload;
import antan.itemlock.network.OpenScreenPayload;
import antan.itemlock.network.RequestViewPayload;
import antan.itemlock.network.ServerNetwork;
import antan.itemlock.network.ViewPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;

@Mod(ItemLock.MOD_ID)
public final class ItemLockNeoForge {
    public ItemLockNeoForge(IEventBus modEventBus) {
        ItemLock.init(new NeoForgePlatformService());
        ItemLockApi.registerInventoryProvider(new ItemHandlerInventoryProvider());
        if (ModList.get().isLoaded("curios")) {
            ItemLockApi.registerInventoryProvider(new CuriosInventoryProvider());
        }
        NeoForge.EVENT_BUS.addListener((PermissionGatherEvent.Nodes event) -> NeoForgePlatformService.registerNodes(event));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ItemLock.onPlayerJoin(player);
            }
        });
        modEventBus.addListener(ItemLockNeoForge::registerPayloads);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> ItemLockCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> ItemLock.onServerStarting(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> ItemLock.onServerTick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ItemLock.onServerStopped(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerNetwork.onDisconnect(player);
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2").optional();
        registrar.playToServer(HelloPayload.TYPE, HelloPayload.CODEC,
                (payload, context) -> ServerNetwork.onHello((ServerPlayer) context.player(), payload));
        registrar.playToServer(RequestViewPayload.TYPE, RequestViewPayload.CODEC,
                (payload, context) -> ServerNetwork.onRequestView((ServerPlayer) context.player(), payload));
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.CODEC,
                (payload, context) -> ServerNetwork.onAction((ServerPlayer) context.player(), payload));
        registrar.playToClient(OpenScreenPayload.TYPE, OpenScreenPayload.CODEC, ClientPayloadHandlers::onOpen);
        registrar.playToClient(ViewPayload.TYPE, ViewPayload.CODEC, ClientPayloadHandlers::onView);
    }
}
