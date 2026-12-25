package antan.itemlock.neoforge;

import antan.itemlock.ItemLock;
import antan.itemlock.permission.PermissionNodeId;
import antan.itemlock.platform.PlatformService;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

public final class NeoForgePlatformService implements PlatformService {
    private static final Map<PermissionNodeId, PermissionNode<Boolean>> NODES = createNodes();

    private static Map<PermissionNodeId, PermissionNode<Boolean>> createNodes() {
        Map<PermissionNodeId, PermissionNode<Boolean>> nodes = new EnumMap<>(PermissionNodeId.class);
        for (PermissionNodeId id : PermissionNodeId.values()) {
            nodes.put(id, new PermissionNode<>(ItemLock.MOD_ID, id.path(), PermissionTypes.BOOLEAN,
                    (player, uuid, context) -> player != null && player.hasPermissions(id.defaultLevel())));
        }
        return nodes;
    }

    static void registerNodes(PermissionGatherEvent.Nodes event) {
        NODES.values().forEach(event::addNodes);
    }

    @Override
    public boolean hasPermission(ServerPlayer player, PermissionNodeId node) {
        return PermissionAPI.getPermission(player, NODES.get(node));
    }

    @Override
    public String loaderName() {
        return "NeoForge";
    }

    @Override
    public Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public void sendToClient(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }
}
