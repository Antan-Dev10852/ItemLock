package antan.itemlock.network;

import antan.itemlock.ItemLock;
import antan.itemlock.gui.Icons;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.KnownPlayers;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.LockService;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.lock.PlayerLocks;
import antan.itemlock.storage.ConfiscationStore.ConfiscatedItem;
import antan.itemlock.storage.HistoryLog;
import antan.itemlock.storage.RecordFilter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

final class ViewBuilder {
    private ViewBuilder() {
    }

    static List<ViewRow> build(ServerPlayer player, int view, String arg, String filter) {
        LockService service = ItemLock.locks().orElse(null);
        if (service == null) {
            return List.of();
        }
        List<ViewRow> rows = new ArrayList<>();
        switch (view) {
            case ViewIds.GLOBAL -> locks(rows, service.snapshot().global().values(), "global", true);
            case ViewIds.PLAYERS -> players(rows, player, service);
            case ViewIds.PLAYER -> playerLocks(rows, service, parseUuid(arg));
            case ViewIds.CONFISCATED -> confiscated(rows, RecordFilter.parse(filter));
            case ViewIds.HISTORY -> history(rows, player, arg, RecordFilter.parse(filter));
            case ViewIds.GROUPS -> service.snapshot().groups().values().stream()
                    .sorted(Comparator.comparing(LockGroup::name))
                    .forEach(group -> rows.add(new ViewRow(group.name(), "minecraft:chest", group.name(),
                            List.of(String.valueOf(group.locks().size()), String.valueOf(group.members().size())))));
            case ViewIds.GROUP -> group(rows, service.snapshot().groups().get(arg));
            case ViewIds.ASSIGN -> assign(rows, player, service.snapshot().groups().get(arg));
            default -> {
            }
        }
        return rows;
    }

    private static void playerLocks(List<ViewRow> rows, LockService service, UUID uuid) {
        if (uuid == null) {
            return;
        }
        PlayerLocks own = service.snapshot().players().get(uuid);
        if (own != null) {
            locks(rows, own.locks().values(), "player", true);
        }
        for (LockGroup group : service.groupsOf(uuid)) {
            locks(rows, group.locks().values(), "group " + group.name(), false);
        }
        locks(rows, service.snapshot().global().values(), "global", false);
    }

    private static void locks(List<ViewRow> rows, Collection<ItemLockEntry> entries, String scope, boolean removable) {
        Instant now = Instant.now();
        entries.stream()
                .filter(entry -> !entry.isExpired(now))
                .sorted(Comparator.comparing(ItemLockEntry::item))
                .forEach(entry -> rows.add(lockRow(entry, scope, removable)));
    }

    private static ViewRow lockRow(ItemLockEntry entry, String scope, boolean removable) {
        ResourceLocation key = entry.item();
        String expires = entry.expiresAt() == null ? "" : Icons.shortTime(entry.expiresAt().toString());
        String icon = LockTargets.isTag(key) ? "minecraft:name_tag"
                : LockTargets.isMod(key) ? "minecraft:ender_chest"
                : LockTargets.iconItem(key).toString();
        List<String> extra = new ArrayList<>();
        if (entry.condition() != null) {
            extra.add(entry.condition().serialize());
        }
        if (!entry.actions().isEmpty()) {
            extra.add("only:" + entry.actionList());
        }
        if (entry.reason() != null) {
            extra.add(entry.reason());
        }
        return new ViewRow(removable ? key.toString() : "", icon, LockTargets.display(key),
                List.of(scope, entry.creator().name(), Icons.shortTime(entry.createdAt().toString()), expires,
                        String.join(", ", extra)));
    }

    private static void players(List<ViewRow> rows, ServerPlayer viewer, LockService service) {
        KnownPlayers.byName(viewer.server).forEach((name, uuid) -> {
            PlayerLocks locks = service.snapshot().players().get(uuid);
            rows.add(new ViewRow(uuid.toString(), "minecraft:player_head", name,
                    List.of(viewer.server.getPlayerList().getPlayer(uuid) != null ? "online" : "offline",
                            String.valueOf(locks == null ? 0 : locks.locks().size()))));
        });
    }

    private static void group(List<ViewRow> rows, LockGroup group) {
        if (group == null) {
            return;
        }
        locks(rows, group.locks().values(), "group " + group.name(), true);
        group.members().entrySet().stream()
                .sorted((first, second) -> first.getValue().compareToIgnoreCase(second.getValue()))
                .forEach(member -> rows.add(new ViewRow("member:" + member.getKey(), "minecraft:player_head",
                        member.getValue(), List.of("member"))));
    }

    private static void assign(List<ViewRow> rows, ServerPlayer viewer, LockGroup group) {
        if (group == null) {
            return;
        }
        KnownPlayers.byName(viewer.server).forEach((name, uuid) -> rows.add(new ViewRow(uuid.toString(),
                "minecraft:player_head", name, List.of(group.members().containsKey(uuid) ? "member" : "other"))));
    }

    private static void confiscated(List<ViewRow> rows, RecordFilter filter) {
        ItemLock.confiscations().ifPresent(store -> {
            List<ConfiscatedItem> items = store.items();
            for (int index = items.size() - 1; index >= 0; index--) {
                ConfiscatedItem item = items.get(index);
                if (filter.matches(item.ownerName(), item.item(), item.confiscatedAt())) {
                    rows.add(new ViewRow(item.id().substring(0, Math.min(8, item.id().length())), item.item(), item.item(),
                            List.of(item.ownerName(), item.scope().toLowerCase(Locale.ROOT),
                                    Icons.shortTime(item.confiscatedAt()), String.valueOf(item.count()))));
                }
            }
        });
    }

    private static void history(List<ViewRow> rows, ServerPlayer viewer, String arg, RecordFilter filter) {
        UUID uuid = parseUuid(arg);
        ItemLock.history().ifPresent(log -> {
            for (HistoryLog.Event event : log.newestFirst()) {
                if (uuid != null && !uuid.toString().equals(event.player())) {
                    continue;
                }
                if (!filter.matches(event.playerName(), event.item(), event.time())) {
                    continue;
                }
                rows.add(new ViewRow("", event.item() == null ? "" : event.item(), event.type(),
                        List.of(Icons.shortTime(event.time()), String.valueOf(event.count()),
                                event.actor() == null ? "" : event.actor(), event.detail() == null ? "" : event.detail())));
            }
        });
    }

    static UUID parseUuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
