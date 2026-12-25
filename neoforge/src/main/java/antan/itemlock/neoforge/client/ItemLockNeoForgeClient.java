package antan.itemlock.neoforge.client;

import antan.itemlock.ItemLock;
import antan.itemlock.client.ClientNetwork;
import antan.itemlock.client.ItemLockClient;
import antan.itemlock.network.HelloPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = ItemLock.MOD_ID, dist = Dist.CLIENT)
public final class ItemLockNeoForgeClient {
    public ItemLockNeoForgeClient() {
        ItemLockClient.init(payload -> PacketDistributor.sendToServer(payload));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null && connection.hasChannel(HelloPayload.TYPE)) {
                ClientNetwork.sendHello();
            }
        });
    }
}
