package antan.itemlock.message;

import net.minecraft.network.chat.Component;

public final class Messages {
    public static final Msg NOT_READY = new Msg("message.itemlock.command.not_ready", "Item Lock is not ready yet.");
    public static final Msg SAVE_FAILED = new Msg("message.itemlock.command.save_failed", "Could not save the lock data. Check the server log.");
    public static final Msg INVALID_ITEM = new Msg("message.itemlock.command.invalid_item", "Unknown item: %s");
    public static final Msg INVALID_DURATION = new Msg("message.itemlock.command.invalid_duration", "Invalid duration. Use a number followed by s, m, h or d, for example 30m.");
    public static final Msg NO_PLAYER = new Msg("message.itemlock.command.no_player", "No matching player was found.");
    public static final Msg GLOBAL_LOCKED = new Msg("message.itemlock.command.global.locked", "Locked %s for all non-admin players.");
    public static final Msg GLOBAL_ALREADY = new Msg("message.itemlock.command.global.already", "%s is already locked globally.");
    public static final Msg GLOBAL_UNLOCKED = new Msg("message.itemlock.command.global.unlocked", "Removed the global lock on %s.");
    public static final Msg GLOBAL_NOT_LOCKED = new Msg("message.itemlock.command.global.not_locked", "%s is not locked globally.");
    public static final Msg GLOBAL_EMPTY = new Msg("message.itemlock.command.global.empty", "No items are locked globally.");
    public static final Msg GLOBAL_HEADER = new Msg("message.itemlock.command.global.header", "Global locks (%s):");
    public static final Msg PLAYER_LOCKED = new Msg("message.itemlock.command.player.locked", "Locked %s for %s.");
    public static final Msg PLAYER_ALREADY = new Msg("message.itemlock.command.player.already", "%s is already locked for %s.");
    public static final Msg PLAYER_UNLOCKED = new Msg("message.itemlock.command.player.unlocked", "Removed the lock on %s for %s.");
    public static final Msg PLAYER_NOT_LOCKED = new Msg("message.itemlock.command.player.not_locked", "%s is not locked for %s.");
    public static final Msg PLAYER_EMPTY = new Msg("message.itemlock.command.player.empty", "%s has no individual locks.");
    public static final Msg PLAYER_HEADER = new Msg("message.itemlock.command.player.header", "Locks for %s (%s):");
    public static final Msg CHECK_GLOBAL = new Msg("message.itemlock.command.check.global", "%s is locked globally.");
    public static final Msg CHECK_NOT_GLOBAL = new Msg("message.itemlock.command.check.not_global", "%s is not locked globally.");
    public static final Msg CHECK_PLAYERS = new Msg("message.itemlock.command.check.players", "Individually locked for: %s");
    public static final Msg CHECK_NO_PLAYERS = new Msg("message.itemlock.command.check.no_players", "No player has an individual lock on %s.");
    public static final Msg LIST_HEADER = new Msg("message.itemlock.command.list.header", "Active item locks:");
    public static final Msg LIST_EMPTY = new Msg("message.itemlock.command.list.empty", "There are no active item locks.");
    public static final Msg RELOAD_SUCCESS = new Msg("message.itemlock.command.reload.success", "Item Lock configuration reloaded.");
    public static final Msg RELOAD_FAILURE = new Msg("message.itemlock.command.reload.failure", "Could not reload the configuration, the previous settings are still active.");
    public static final Msg ENTRY = new Msg("message.itemlock.command.entry", "%s (by %s, %s)");
    public static final Msg ENTRY_PERMANENT = new Msg("message.itemlock.command.entry.permanent", "permanent");
    public static final Msg ENTRY_EXPIRES = new Msg("message.itemlock.command.entry.expires", "expires %s");

    public static final Msg DENIED_GLOBAL = new Msg("message.itemlock.denied.global", "This item is globally restricted.");
    public static final Msg DENIED_PLAYER = new Msg("message.itemlock.denied.player", "This item has been restricted for your account.");
    public static final Msg ALERT_DENIED = new Msg("message.itemlock.alert.denied", "[Item Lock] %s was denied %s via %s (%s lock).");
    public static final Msg ALERT_CONFISCATED = new Msg("message.itemlock.alert.confiscated", "[Item Lock] %s had %s x%s confiscated from the %s (%s lock).");
    public static final Msg ALERT_DELETED = new Msg("message.itemlock.alert.deleted", "[Item Lock] %s had %s x%s deleted from the %s (%s lock).");
    public static final Msg REMOVED_NOTICE = new Msg("message.itemlock.removed", "%s x%s was removed from your %s because it is restricted.");
    public static final Msg SCOPE_GLOBAL = new Msg("message.itemlock.scope.global", "global");
    public static final Msg SCOPE_PLAYER = new Msg("message.itemlock.scope.player", "individual");
    public static final Msg ACTION_PICKUP = new Msg("message.itemlock.action.pickup", "item pickup");
    public static final Msg ACTION_INSERT = new Msg("message.itemlock.action.insert", "inventory insertion");
    public static final Msg ACTION_SLOT = new Msg("message.itemlock.action.slot", "slot placement");
    public static final Msg ACTION_CRAFT = new Msg("message.itemlock.action.craft", "crafting, processing or trade result");
    public static final Msg ACTION_TRANSFER = new Msg("message.itemlock.action.transfer", "container transfer");
    public static final Msg ACTION_USE = new Msg("message.itemlock.action.use", "item use");
    public static final Msg LOCATION_INVENTORY = new Msg("message.itemlock.location.inventory", "inventory");
    public static final Msg LOCATION_ENDER = new Msg("message.itemlock.location.ender", "ender chest");
    public static final Msg LOCATION_CURSOR = new Msg("message.itemlock.location.cursor", "cursor");

    public static final Msg CONF_HEADER = new Msg("message.itemlock.confiscated.header", "Confiscated items for %s (%s):");
    public static final Msg CONF_EMPTY = new Msg("message.itemlock.confiscated.empty", "%s has no confiscated items.");
    public static final Msg CONF_ENTRY = new Msg("message.itemlock.confiscated.entry", "[%s] %s x%s - %s lock - %s");
    public static final Msg CONF_NOT_FOUND = new Msg("message.itemlock.confiscated.not_found", "No confiscated item matches %s.");
    public static final Msg CONF_AMBIGUOUS = new Msg("message.itemlock.confiscated.ambiguous", "More than one confiscated item matches %s.");
    public static final Msg CONF_RESTORED = new Msg("message.itemlock.confiscated.restored", "Restored %s x%s to %s.");
    public static final Msg CONF_TAKEN = new Msg("message.itemlock.confiscated.taken", "Took %s x%s into your inventory.");
    public static final Msg CONF_DESTROYED = new Msg("message.itemlock.confiscated.destroyed", "Destroyed %s x%s.");
    public static final Msg CONF_DISABLED = new Msg("message.itemlock.confiscated.disabled", "Recovering confiscated items is disabled in the configuration.");
    public static final Msg CONF_OWNER_OFFLINE = new Msg("message.itemlock.confiscated.offline", "%s is offline. Use take to recover the item yourself.");
    public static final Msg CONF_STILL_LOCKED = new Msg("message.itemlock.confiscated.still_locked", "%s is still locked for that player. Unlock it first.");
    public static final Msg CONF_NO_SPACE = new Msg("message.itemlock.confiscated.no_space", "There is no free inventory slot.");
    public static final Msg CONF_PLAYER_ONLY = new Msg("message.itemlock.confiscated.player_only", "Only a player can use this command.");
    public static final Msg CONF_CORRUPT = new Msg("message.itemlock.confiscated.corrupt", "That stored item could not be read and was left untouched.");
    public static final Msg HISTORY_HEADER = new Msg("message.itemlock.history.header", "Recent events for %s:");
    public static final Msg HISTORY_EMPTY = new Msg("message.itemlock.history.empty", "No recorded events for %s.");
    public static final Msg HISTORY_ENTRY = new Msg("message.itemlock.history.entry", "%s %s %s x%s %s");

    public static final Msg INVALID_OPTIONS = new Msg("message.itemlock.command.invalid_options", "Invalid options. Use 30m, until <advancement>, in <dimension>, only:use,equip and reason:text.");
    public static final Msg FEATURE_DISABLED = new Msg("message.itemlock.command.feature_disabled", "That feature is disabled in the configuration: %s");
    public static final Msg INVALID_MOD = new Msg("message.itemlock.command.invalid_mod", "No registered items belong to %s.");
    public static final Msg EXCEPT_ADDED = new Msg("message.itemlock.command.except.added", "Added an exception for %s (%s).");
    public static final Msg EXCEPT_REMOVED = new Msg("message.itemlock.command.except.removed", "Removed the exception for %s (%s).");
    public static final Msg EXCEPT_ALREADY = new Msg("message.itemlock.command.except.already", "%s already has an exception (%s).");
    public static final Msg EXCEPT_MISSING = new Msg("message.itemlock.command.except.missing", "%s has no exception (%s).");
    public static final Msg ENTRY_CONDITION = new Msg("message.itemlock.command.entry.condition", "condition: %s");

    public static final Msg SCOPE_GROUP = new Msg("message.itemlock.scope.group", "group %s");
    public static final Msg REASON = new Msg("message.itemlock.reason", "Reason: %s");
    public static final Msg ACTION_EQUIP = new Msg("message.itemlock.action.equip", "equipping");
    public static final Msg ACTION_ATTACK = new Msg("message.itemlock.action.attack", "attacking");
    public static final Msg ACTION_MINE = new Msg("message.itemlock.action.mine", "mining");
    public static final Msg ACTION_DROP = new Msg("message.itemlock.action.drop", "dropping");
    public static final Msg ALERT_FULL = new Msg("message.itemlock.alert.full", "[Item Lock] Recovery storage for %s is full.");
    public static final Msg CLAIM_NOTICE = new Msg("message.itemlock.claim.notice", "You have %s confiscated stack(s) to recover with /itemlock claim.");
    public static final Msg CLAIM_DONE = new Msg("message.itemlock.claim.done", "Recovered %s stack(s), %s still waiting.");
    public static final Msg CLAIM_NOTHING = new Msg("message.itemlock.claim.nothing", "You have nothing to claim.");
    public static final Msg CONF_CONFIRM = new Msg("message.itemlock.confiscated.confirm", "This cannot be undone. Run /itemlock confiscated destroy %s confirm");
    public static final Msg CONF_FOUND = new Msg("message.itemlock.confiscated.found", "[%s] %s x%s - %s - %s");
    public static final Msg SEARCH_RESULTS = new Msg("message.itemlock.search.results", "%s matching record(s):");
    public static final Msg ENTRY_ACTIONS = new Msg("message.itemlock.command.entry.actions", "only: %s");
    public static final Msg INVALID_TARGET = new Msg("message.itemlock.command.invalid_target", "Invalid target: %s");
    public static final Msg CHECK_GROUPS = new Msg("message.itemlock.command.check.groups", "Locked in groups: %s");
    public static final Msg PREVIEW_PLAYER = new Msg("message.itemlock.preview.player", "%s: %s item(s)");
    public static final Msg PREVIEW_REMOVE = new Msg("message.itemlock.preview.remove", "Dry run for %s: %s online player(s) would lose items. Nothing was changed.");
    public static final Msg PREVIEW_RESTRICT = new Msg("message.itemlock.preview.restrict", "Dry run for %s: %s online player(s) hold it and would be restricted. Nothing was changed.");
    public static final Msg GROUP_CREATED = new Msg("message.itemlock.group.created", "Created group %s.");
    public static final Msg GROUP_DELETED = new Msg("message.itemlock.group.deleted", "Deleted group %s.");
    public static final Msg GROUP_MISSING = new Msg("message.itemlock.group.missing", "There is no group named %s.");
    public static final Msg GROUP_INVALID = new Msg("message.itemlock.group.invalid", "Cannot create %s. Use a new name of a-z, 0-9, _ or -.");
    public static final Msg GROUP_ASSIGNED = new Msg("message.itemlock.group.assigned", "Added %s to group %s.");
    public static final Msg GROUP_UNASSIGNED = new Msg("message.itemlock.group.unassigned", "Removed %s from group %s.");
    public static final Msg GROUP_UNCHANGED = new Msg("message.itemlock.group.unchanged", "Nothing changed for %s in group %s.");
    public static final Msg GROUP_NONE = new Msg("message.itemlock.group.none", "There are no lock groups.");
    public static final Msg GROUP_SUMMARY = new Msg("message.itemlock.group.summary", "%s: %s lock(s), %s member(s)");
    public static final Msg GROUP_MEMBERS = new Msg("message.itemlock.group.members", "Members: %s");

    private Messages() {
    }

    public record Msg(String key, String fallback) {
        public Component get(Object... args) {
            return Component.translatableWithFallback(key, fallback, args);
        }
    }
}
