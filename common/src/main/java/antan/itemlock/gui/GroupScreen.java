package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GroupScreen implements GuiScreen {
    private final String name;
    private final int page;

    public GroupScreen(String name, int page) {
        this.name = name;
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_GROUP.get(name);
    }

    @Override
    public void build(GuiBuilder b) {
        LockGroup group = ItemLock.locks().map(service -> service.snapshot().groups().get(name)).orElse(null);
        if (group == null) {
            b.back(new GroupsScreen(0));
            return;
        }
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        group.locks().values().stream()
                .sorted(Comparator.comparing(ItemLockEntry::item))
                .forEach(entry -> {
                    List<Component> lore = LockIcons.describe(entry, b.canManage());
                    GuiAction action = b.canManage() ? (type, button) -> {
                        b.run("itemlock group remove " + name + " " + LockTargets.spec(entry.item()));
                        GuiService.openLater(b.player(), new GroupScreen(name, page));
                    } : null;
                    entries.add(new GuiBuilder.Entry(LockIcons.iconFor(entry, lore), action));
                });
        group.members().values().stream().sorted(String.CASE_INSENSITIVE_ORDER).forEach(member -> {
            GuiAction action = b.canManage() ? (type, button) -> {
                b.run("itemlock group unassign " + name + " " + member);
                GuiService.openLater(b.player(), new GroupScreen(name, page));
            } : null;
            entries.add(new GuiBuilder.Entry(Icons.named(Items.PLAYER_HEAD, Component.literal(member),
                    b.canManage() ? List.of(GuiMessages.LORE_MEMBER_REMOVE.get()) : List.of()), action));
        });
        b.paged(entries, page, next -> new GroupScreen(name, next));
        if (b.canManage()) {
            b.navigate(46, Icons.named(Items.PLAYER_HEAD, GuiMessages.BTN_ASSIGN.get(), List.of()),
                    new PlayersScreen(PlayersScreen.Mode.ASSIGN, name, 0));
            b.navigate(51, Icons.named(Items.EMERALD, GuiMessages.BTN_ADD.get(), List.of()),
                    new ItemPickerScreen(PickerState.of(LockHolder.group(name), "")));
            b.navigate(52, Icons.named(Items.TNT, GuiMessages.BTN_DELETE_GROUP.get(), List.of()),
                    new ConfirmScreen("itemlock group delete " + name, new GroupsScreen(0)));
        }
        b.back(new GroupsScreen(0));
    }
}
