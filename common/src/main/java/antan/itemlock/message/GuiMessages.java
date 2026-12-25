package antan.itemlock.message;

import antan.itemlock.message.Messages.Msg;

public final class GuiMessages {
    public static final Msg TITLE_MAIN = new Msg("gui.itemlock.title.main", "Item Lock");
    public static final Msg TITLE_GLOBAL = new Msg("gui.itemlock.title.global", "Global Item Locks");
    public static final Msg TITLE_PLAYERS = new Msg("gui.itemlock.title.players", "Player Locks");
    public static final Msg TITLE_PLAYER = new Msg("gui.itemlock.title.player", "Locks: %s");
    public static final Msg TITLE_PICKER = new Msg("gui.itemlock.title.picker", "Select an item");
    public static final Msg TITLE_CONFISCATED = new Msg("gui.itemlock.title.confiscated", "Confiscated Items");
    public static final Msg TITLE_HISTORY_PLAYERS = new Msg("gui.itemlock.title.history_players", "History: choose a player");
    public static final Msg TITLE_HISTORY = new Msg("gui.itemlock.title.history", "History: %s");
    public static final Msg TITLE_INFO = new Msg("gui.itemlock.title.info", "Configuration");
    public static final Msg BTN_GLOBAL = new Msg("gui.itemlock.button.global", "Global Item Locks");
    public static final Msg BTN_PLAYERS = new Msg("gui.itemlock.button.players", "Player Locks");
    public static final Msg BTN_CONFISCATED = new Msg("gui.itemlock.button.confiscated", "Confiscated Items");
    public static final Msg BTN_HISTORY = new Msg("gui.itemlock.button.history", "Lock History");
    public static final Msg BTN_INFO = new Msg("gui.itemlock.button.info", "Configuration Information");
    public static final Msg BTN_BACK = new Msg("gui.itemlock.button.back", "Back");
    public static final Msg BTN_PREVIOUS = new Msg("gui.itemlock.button.previous", "Previous page");
    public static final Msg BTN_NEXT = new Msg("gui.itemlock.button.next", "Next page");
    public static final Msg BTN_ADD = new Msg("gui.itemlock.button.add", "Add a lock");
    public static final Msg BTN_FILTER = new Msg("gui.itemlock.button.filter", "Filter by mod: %s");
    public static final Msg FILTER_ALL = new Msg("gui.itemlock.filter.all", "all");
    public static final Msg PAGE = new Msg("gui.itemlock.page", "Page %s of %s");
    public static final Msg LORE_BY = new Msg("gui.itemlock.lore.by", "Locked by %s");
    public static final Msg LORE_CREATED = new Msg("gui.itemlock.lore.created", "Created %s");
    public static final Msg LORE_EXPIRES = new Msg("gui.itemlock.lore.expires", "Expires %s");
    public static final Msg LORE_PERMANENT = new Msg("gui.itemlock.lore.permanent", "Permanent");
    public static final Msg LORE_UNLOCK = new Msg("gui.itemlock.lore.unlock", "Click to remove this lock");
    public static final Msg LORE_LOCK = new Msg("gui.itemlock.lore.lock", "Click to lock this item");
    public static final Msg LORE_OPEN = new Msg("gui.itemlock.lore.open", "Click to open");
    public static final Msg LORE_CYCLE = new Msg("gui.itemlock.lore.cycle", "Click to change the filter");
    public static final Msg LORE_RESTORE = new Msg("gui.itemlock.lore.restore", "Click: restore to the owner");
    public static final Msg LORE_TAKE = new Msg("gui.itemlock.lore.take", "Shift-click: take it yourself");
    public static final Msg LORE_DESTROY = new Msg("gui.itemlock.lore.destroy", "Shift-right-click: destroy it");
    public static final Msg LORE_OWNER = new Msg("gui.itemlock.lore.owner", "Owner: %s");
    public static final Msg LORE_SCOPE = new Msg("gui.itemlock.lore.scope", "Restriction: %s");
    public static final Msg LORE_ID = new Msg("gui.itemlock.lore.id", "ID: %s");
    public static final Msg LORE_LOCKS = new Msg("gui.itemlock.lore.locks", "%s individual lock(s)");
    public static final Msg LORE_ONLINE = new Msg("gui.itemlock.lore.online", "Online");
    public static final Msg LORE_OFFLINE = new Msg("gui.itemlock.lore.offline", "Offline");
    public static final Msg LORE_STACK = new Msg("gui.itemlock.lore.stack", "%s x%s");
    public static final Msg LORE_ACTOR = new Msg("gui.itemlock.lore.actor", "By %s");
    public static final Msg LORE_UNKNOWN_ITEM = new Msg("gui.itemlock.lore.unknown_item", "This item is not registered on this server");
    public static final Msg INFO_LINE = new Msg("gui.itemlock.info.line", "%s: %s");
    public static final Msg EMPTY = new Msg("gui.itemlock.empty", "Nothing here yet");

    public static final Msg TAB_GLOBAL = new Msg("gui.itemlock.tab.global", "Global");
    public static final Msg TAB_PLAYERS = new Msg("gui.itemlock.tab.players", "Players");
    public static final Msg TAB_CONFISCATED = new Msg("gui.itemlock.tab.confiscated", "Confiscated");
    public static final Msg SEARCH_HINT = new Msg("gui.itemlock.search_hint", "Search by name or identifier");

    public static final Msg TITLE_GROUPS = new Msg("gui.itemlock.title.groups", "Lock Groups");
    public static final Msg TITLE_GROUP = new Msg("gui.itemlock.title.group", "Group: %s");
    public static final Msg TITLE_ASSIGN = new Msg("gui.itemlock.title.assign", "Members: %s");
    public static final Msg TITLE_TAGS = new Msg("gui.itemlock.title.tags", "Select a tag");
    public static final Msg TITLE_CONFIRM = new Msg("gui.itemlock.title.confirm", "Are you sure?");
    public static final Msg BTN_GROUPS = new Msg("gui.itemlock.button.groups", "Lock Groups");
    public static final Msg BTN_ASSIGN = new Msg("gui.itemlock.button.assign", "Members");
    public static final Msg BTN_CREATE = new Msg("gui.itemlock.button.create", "Create");
    public static final Msg BTN_DELETE_GROUP = new Msg("gui.itemlock.button.delete_group", "Delete group");
    public static final Msg BTN_CONFIRM = new Msg("gui.itemlock.button.confirm", "Confirm");
    public static final Msg BTN_CANCEL = new Msg("gui.itemlock.button.cancel", "Cancel");
    public static final Msg BTN_HISTORY_SHORT = new Msg("gui.itemlock.button.history_short", "History");
    public static final Msg BTN_ALL_HISTORY = new Msg("gui.itemlock.button.all_history", "All history");
    public static final Msg BTN_MODE = new Msg("gui.itemlock.button.mode", "Target: %s");
    public static final Msg BTN_DURATION = new Msg("gui.itemlock.button.duration", "Duration: %s");
    public static final Msg BTN_ACTIONS = new Msg("gui.itemlock.button.actions", "Blocks: %s");
    public static final Msg BTN_DIMENSION = new Msg("gui.itemlock.button.dimension", "Dimension: %s");
    public static final Msg BTN_FILTER_PLAYER = new Msg("gui.itemlock.button.filter_player", "Player: %s");
    public static final Msg BTN_FILTER_DATE = new Msg("gui.itemlock.button.filter_date", "Since: %s");
    public static final Msg BTN_MODE_LOCK = new Msg("gui.itemlock.button.mode_lock", "Mode: lock");
    public static final Msg BTN_MODE_EXCEPT = new Msg("gui.itemlock.button.mode_except", "Mode: except");
    public static final Msg BTN_MODE_PREVIEW = new Msg("gui.itemlock.button.mode_preview", "Mode: dry run");
    public static final Msg LORE_PREVIEW = new Msg("gui.itemlock.lore.preview", "Right-click: dry run");
    public static final Msg LORE_CREATE_GROUP = new Msg("gui.itemlock.lore.create_group", "Create with /itemlock group create <name>");
    public static final Msg LORE_GROUP = new Msg("gui.itemlock.lore.group", "%s lock(s), %s member(s)");
    public static final Msg LORE_GROUP_DELETE = new Msg("gui.itemlock.lore.group_delete", "Shift-right-click: delete group");
    public static final Msg LORE_CONFIRM = new Msg("gui.itemlock.lore.confirm", "Shift-right-click again to confirm");
    public static final Msg LORE_MEMBER = new Msg("gui.itemlock.lore.member", "Member");
    public static final Msg LORE_MEMBER_ADD = new Msg("gui.itemlock.lore.member_add", "Click to add to the group");
    public static final Msg LORE_MEMBER_REMOVE = new Msg("gui.itemlock.lore.member_remove", "Click to remove from the group");
    public static final Msg TAB_GROUPS = new Msg("gui.itemlock.tab.groups", "Groups");
    public static final Msg OPTIONS_HINT = new Msg("gui.itemlock.options_hint", "7d only:use reason:text");
    public static final Msg FILTER_HINT = new Msg("gui.itemlock.filter_hint", "player: item: since:7d");
    public static final Msg GROUP_HINT = new Msg("gui.itemlock.group_hint", "New group name");
    public static final Msg ENTER_HINT = new Msg("gui.itemlock.enter_hint", "Enter: apply #tag, mod:*, item{}");

    private GuiMessages() {
    }
}
