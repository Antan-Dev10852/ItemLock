package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.KnownPlayers;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.PlayerLocks;
import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PlayersScreen implements GuiScreen {
    public enum Mode {
        LOCKS,
        HISTORY,
        ASSIGN
    }

    private final Mode mode;
    private final String group;
    private final int page;

    public PlayersScreen(Mode mode, String group, int page) {
        this.mode = mode;
        this.group = group;
        this.page = page;
    }

    @Override
    public Component title() {
        return mode == Mode.HISTORY ? GuiMessages.TITLE_HISTORY_PLAYERS.get() : GuiMessages.TITLE_PLAYERS.get();
    }

    @Override
    public void build(GuiBuilder b) {
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        KnownPlayers.byName(b.player().server).forEach((name, uuid) -> entries.add(entry(b, name, uuid)));
        b.paged(entries, page, next -> new PlayersScreen(mode, group, next));
        if (mode == Mode.HISTORY) {
            b.navigate(48, Icons.named(Items.BOOK, GuiMessages.BTN_ALL_HISTORY.get(), List.of(GuiMessages.LORE_OPEN.get())),
                    new HistoryScreen(null, "*", "", 0));
        }
        b.back(mode == Mode.ASSIGN ? new GroupScreen(group, 0) : new MainScreen());
    }

    private GuiBuilder.Entry entry(GuiBuilder b, String name, UUID uuid) {
        List<Component> lore = new ArrayList<>();
        lore.add(b.player().server.getPlayerList().getPlayer(uuid) != null
                ? GuiMessages.LORE_ONLINE.get() : GuiMessages.LORE_OFFLINE.get());
        int locks = ItemLock.locks().map(service -> {
            PlayerLocks own = service.snapshot().players().get(uuid);
            return own == null ? 0 : own.locks().size();
        }).orElse(0);
        lore.add(GuiMessages.LORE_LOCKS.get(locks));
        GuiAction action;
        if (mode == Mode.ASSIGN) {
            boolean member = ItemLock.locks().map(service -> {
                LockGroup found = service.snapshot().groups().get(group);
                return found != null && found.members().containsKey(uuid);
            }).orElse(false);
            lore.add(member ? GuiMessages.LORE_MEMBER_REMOVE.get() : GuiMessages.LORE_MEMBER_ADD.get());
            action = (type, button) -> {
                b.run("itemlock group " + (member ? "unassign " : "assign ") + group + " " + name);
                GuiService.openLater(b.player(), new PlayersScreen(mode, group, page));
            };
        } else {
            lore.add(GuiMessages.LORE_OPEN.get());
            GuiScreen target = mode == Mode.LOCKS ? new PlayerLocksScreen(uuid, name, 0) : new HistoryScreen(uuid, name, "", 0);
            action = (type, button) -> GuiService.openLater(b.player(), target);
        }
        return new GuiBuilder.Entry(Icons.named(Items.PLAYER_HEAD, Component.literal(name), lore), action);
    }
}
