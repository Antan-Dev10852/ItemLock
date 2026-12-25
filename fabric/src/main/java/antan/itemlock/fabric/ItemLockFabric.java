package antan.itemlock.fabric;

import antan.itemlock.ItemLock;
import antan.itemlock.api.ItemLockApi;
import antan.itemlock.command.ItemLockCommand;
import antan.itemlock.network.ActionPayload;
import antan.itemlock.network.HelloPayload;
import antan.itemlock.network.OpenScreenPayload;
import antan.itemlock.network.RequestViewPayload;
import antan.itemlock.network.ServerNetwork;
import antan.itemlock.network.ViewPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

public final class ItemLockFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ItemLock.init(new FabricPlatformService());
        if (FabricLoader.getInstance().isModLoaded("trinkets")) {
            ItemLockApi.registerInventoryProvider(new TrinketsInventoryProvider());
        }
        PayloadTypeRegistry.playC2S().register(HelloPayload.TYPE, HelloPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestViewPayload.TYPE, RequestViewPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenScreenPayload.TYPE, OpenScreenPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ViewPayload.TYPE, ViewPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(HelloPayload.TYPE,
                (payload, context) -> ServerNetwork.onHello(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(RequestViewPayload.TYPE,
                (payload, context) -> ServerNetwork.onRequestView(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
                (payload, context) -> ServerNetwork.onAction(context.player(), payload));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ServerNetwork.onDisconnect(handler.getPlayer()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ItemLock.onPlayerJoin(handler.getPlayer()));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ItemLockCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(ItemLock::onServerStarting);
        ServerTickEvents.END_SERVER_TICK.register(ItemLock::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPED.register(ItemLock::onServerStopped);
    }
}
