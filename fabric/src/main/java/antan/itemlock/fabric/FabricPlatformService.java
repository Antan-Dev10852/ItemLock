package antan.itemlock.fabric;

import antan.itemlock.ItemLock;
import antan.itemlock.permission.PermissionNodeId;
import antan.itemlock.platform.PlatformService;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;

public final class FabricPlatformService implements PlatformService {
    @Override
    public String loaderName() {
        return "Fabric";
    }

    @Override
    public Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean hasPermission(ServerPlayer player, PermissionNodeId node) {
        return Permissions.check(player, ItemLock.MOD_ID + "." + node.path(), player.hasPermissions(node.defaultLevel()));
    }

    @Override
    public void sendToClient(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }
}
