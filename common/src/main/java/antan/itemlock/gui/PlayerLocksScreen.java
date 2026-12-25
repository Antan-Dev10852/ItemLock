package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.lock.PlayerLocks;
import antan.itemlock.message.GuiMessages;
import antan.itemlock.message.Messages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class PlayerLocksScreen implements GuiScreen {
    private final UUID player;
    private final String name;
    private final int page;

    public PlayerLocksScreen(UUID player, String name, int page) {
        this.player = player;
        this.name = name;
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_PLAYER.get(name);
    }

    @Override
    public void build(GuiBuilder b) {
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        ItemLock.locks().ifPresent(service -> {
            PlayerLocks locks = service.snapshot().players().get(player);
            if (locks != null) {
                add(b, entries, locks.locks().values(), Messages.SCOPE_PLAYER.get(), b.canManage());
            }
            for (LockGroup group : service.groupsOf(player)) {
                add(b, entries, group.locks().values(), Messages.SCOPE_GROUP.get(group.name()), false);
            }
            add(b, entries, service.snapshot().global().values(), Messages.SCOPE_GLOBAL.get(), false);
        });
        b.paged(entries, page, next -> new PlayerLocksScreen(player, name, next));
        if (b.canManage()) {
            b.navigate(51, Icons.named(Items.EMERALD, GuiMessages.BTN_ADD.get(), List.of(GuiMessages.LORE_OPEN.get())),
                    new ItemPickerScreen(PickerState.of(LockHolder.player(player, name), "")));
        }
        b.back(new PlayersScreen(PlayersScreen.Mode.LOCKS, "", 0));
    }

    private void add(GuiBuilder b, List<GuiBuilder.Entry> entries, Collection<ItemLockEntry> locks, Component scope,
                     boolean removable) {
        Instant now = Instant.now();
        locks.stream()
                .filter(entry -> !entry.isExpired(now))
                .sorted(Comparator.comparing(ItemLockEntry::item))
                .forEach(entry -> {
                    List<Component> lore = new ArrayList<>();
                    lore.add(GuiMessages.LORE_SCOPE.get(scope));
                    lore.addAll(LockIcons.describe(entry, removable));
                    GuiAction action = removable ? (type, button) -> {
                        b.run("itemlock player " + name + " remove " + LockTargets.spec(entry.item()));
                        GuiService.openLater(b.player(), new PlayerLocksScreen(player, name, page));
                    } : null;
                    entries.add(new GuiBuilder.Entry(LockIcons.iconFor(entry, lore), action));
                });
    }
}
