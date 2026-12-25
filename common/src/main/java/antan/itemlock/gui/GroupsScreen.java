package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.List;

public final class GroupsScreen implements GuiScreen {
    private final int page;

    public GroupsScreen(int page) {
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_GROUPS.get();
    }

    @Override
    public void build(GuiBuilder b) {
        List<GuiBuilder.Entry> entries = ItemLock.locks().map(service -> service.snapshot().groups().values().stream()
                .sorted(Comparator.comparing(LockGroup::name))
                .map(group -> new GuiBuilder.Entry(Icons.named(Items.BUNDLE, Component.literal(group.name()), List.of(
                                GuiMessages.LORE_GROUP.get(group.locks().size(), group.members().size()),
                                GuiMessages.LORE_OPEN.get())),
                        (type, button) -> GuiService.openLater(b.player(), new GroupScreen(group.name(), 0))))
                .toList()).orElse(List.of());
        b.paged(entries, page, GroupsScreen::new);
        b.set(51, Icons.named(Items.OAK_SIGN, GuiMessages.LORE_CREATE_GROUP.get(), List.of()), null);
        b.back(new MainScreen());
    }
}
