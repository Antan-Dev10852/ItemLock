package antan.itemlock.client;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface ClientPlatform {
    void sendToServer(CustomPacketPayload payload);
}
