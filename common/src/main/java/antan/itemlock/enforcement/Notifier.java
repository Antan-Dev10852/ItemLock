package antan.itemlock.enforcement;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.lock.LockMatch;
import antan.itemlock.lock.LockScope;
import antan.itemlock.message.Messages;
import antan.itemlock.permission.PermissionService;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

public final class Notifier {
    private static final int PRUNE_THRESHOLD = 2048;
    private static final Map<String, Long> LAST_SENT = new HashMap<>();

    private Notifier() {
    }

    public static Component scopeLabel(LockMatch match) {
        return switch (match.scope()) {
            case GLOBAL -> Messages.SCOPE_GLOBAL.get();
            case PLAYER -> Messages.SCOPE_PLAYER.get();
            case GROUP -> Messages.SCOPE_GROUP.get(match.source());
        };
    }

    private static Component withReason(Component message, LockMatch match) {
        String reason = match.entry().reason();
        return reason == null ? message : Component.empty().append(message).append(" ").append(Messages.REASON.get(reason));
    }

    public static void storageFull(ServerPlayer player) {
        ItemLockConfig.Notifications settings = ItemLock.configManager().config().notifications;
        if (settings.administrators && allowed("f:" + player.getUUID(), Math.max(60, settings.cooldownSeconds))) {
            alertAdministrators(player, Messages.ALERT_FULL.get(player.getGameProfile().getName()));
        }
    }

    public static void denied(ServerPlayer player, LockMatch match, EnforcementAction action, ResourceLocation item) {
        ItemLockConfig.Notifications settings = ItemLock.configManager().config().notifications;
        if (settings.players && allowed("p:" + player.getUUID() + ":" + item + ":" + action, settings.cooldownSeconds)) {
            Component message = match.scope() == LockScope.GLOBAL ? Messages.DENIED_GLOBAL.get() : Messages.DENIED_PLAYER.get();
            player.displayClientMessage(withReason(message, match), true);
        }
        if (settings.administrators && allowed("a:" + player.getUUID() + ":" + item + ":" + action, settings.cooldownSeconds)) {
            alertAdministrators(player, Messages.ALERT_DENIED.get(
                    player.getGameProfile().getName(), item.toString(), action.label().get(), scopeLabel(match)));
        }
    }

    public static void removed(ServerPlayer player, LockMatch match, ResourceLocation item, int count,
                               Messages.Msg location, boolean deleted) {
        ItemLockConfig.Notifications settings = ItemLock.configManager().config().notifications;
        if (settings.players) {
            player.sendSystemMessage(withReason(Messages.REMOVED_NOTICE.get(item.toString(), count, location.get()), match));
        }
        if (settings.administrators) {
            Messages.Msg alert = deleted ? Messages.ALERT_DELETED : Messages.ALERT_CONFISCATED;
            alertAdministrators(player, alert.get(
                    player.getGameProfile().getName(), item.toString(), count, location.get(), scopeLabel(match)));
        }
    }

    private static void alertAdministrators(ServerPlayer subject, Component message) {
        for (ServerPlayer recipient : subject.server.getPlayerList().getPlayers()) {
            if (recipient != subject && PermissionService.canView(recipient.createCommandSourceStack())) {
                recipient.sendSystemMessage(message);
            }
        }
        ItemLock.LOGGER.info(message.getString());
    }

    private static boolean allowed(String key, int cooldownSeconds) {
        long now = System.currentTimeMillis();
        long window = cooldownSeconds * 1000L;
        Long last = LAST_SENT.get(key);
        if (last != null && now - last < window) {
            return false;
        }
        if (LAST_SENT.size() > PRUNE_THRESHOLD) {
            LAST_SENT.values().removeIf(time -> now - time >= window);
        }
        LAST_SENT.put(key, now);
        return true;
    }
}
