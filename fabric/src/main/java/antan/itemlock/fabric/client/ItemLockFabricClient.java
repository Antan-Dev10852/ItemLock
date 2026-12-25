package antan.itemlock.fabric.client;

import antan.itemlock.client.ClientNetwork;
import antan.itemlock.client.ItemLockClient;
import antan.itemlock.network.HelloPayload;
import antan.itemlock.network.OpenScreenPayload;
import antan.itemlock.network.ViewPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ItemLockFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemLockClient.init(payload -> ClientPlayNetworking.send(payload));
        ClientPlayNetworking.registerGlobalReceiver(OpenScreenPayload.TYPE, (payload, context) -> ClientNetwork.onOpen(payload));
        ClientPlayNetworking.registerGlobalReceiver(ViewPayload.TYPE, (payload, context) -> ClientNetwork.onView(payload));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ClientPlayNetworking.canSend(HelloPayload.TYPE)) {
                ClientNetwork.sendHello();
            }
        });
    }
}
