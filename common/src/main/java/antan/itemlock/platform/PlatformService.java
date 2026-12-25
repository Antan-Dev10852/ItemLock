package antan.itemlock.platform;

import antan.itemlock.permission.PermissionNodeId;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;

public interface PlatformService {
    String loaderName();

    Path configDirectory();

    boolean isModLoaded(String modId);

    boolean hasPermission(ServerPlayer player, PermissionNodeId node);

    void sendToClient(ServerPlayer player, CustomPacketPayload payload);
}
