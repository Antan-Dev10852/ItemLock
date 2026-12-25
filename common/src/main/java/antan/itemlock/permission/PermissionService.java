package antan.itemlock.permission;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

public final class PermissionService {
    private PermissionService() {
    }

    public static boolean bypasses(ServerPlayer player) {
        return levels().adminBypass && has(player, PermissionNodeId.BYPASS);
    }

    public static boolean canManage(CommandSourceStack source) {
        return has(source, PermissionNodeId.MANAGE);
    }

    public static boolean canView(CommandSourceStack source) {
        return canManage(source) || has(source, PermissionNodeId.VIEW);
    }

    public static boolean canClaim(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player != null && has(player, PermissionNodeId.CLAIM);
    }

    static ItemLockConfig.Permissions levels() {
        return ItemLock.configManager().config().permissions;
    }

    private static boolean has(CommandSourceStack source, PermissionNodeId node) {
        ServerPlayer player = source.getPlayer();
        return player == null ? source.hasPermission(node.defaultLevel()) : has(player, node);
    }

    private static boolean has(ServerPlayer player, PermissionNodeId node) {
        if (levels().usePermissionNodes) {
            return ItemLock.platform().hasPermission(player, node);
        }
        return player.hasPermissions(node.defaultLevel());
    }
}
