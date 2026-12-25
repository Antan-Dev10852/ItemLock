package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GlobalLocksScreen implements GuiScreen {
    private final int page;

    public GlobalLocksScreen(int page) {
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_GLOBAL.get();
    }

    @Override
    public void build(GuiBuilder b) {
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        Instant now = Instant.now();
        ItemLock.locks().ifPresent(service -> service.snapshot().global().values().stream()
                .filter(entry -> !entry.isExpired(now))
                .sorted(Comparator.comparing(ItemLockEntry::item))
                .forEach(entry -> entries.add(entry(b, entry))));
        b.paged(entries, page, GlobalLocksScreen::new);
        if (b.canManage()) {
            b.navigate(51, Icons.named(Items.EMERALD, GuiMessages.BTN_ADD.get(), List.of(GuiMessages.LORE_OPEN.get())),
                    new ItemPickerScreen(PickerState.of(LockHolder.GLOBAL, "")));
        }
        b.back(new MainScreen());
    }

    private GuiBuilder.Entry entry(GuiBuilder b, ItemLockEntry entry) {
        List<Component> lore = LockIcons.describe(entry, b.canManage());
        GuiAction action = b.canManage() ? (type, button) -> {
            b.run("itemlock global remove " + LockTargets.spec(entry.item()));
            GuiService.openLater(b.player(), new GlobalLocksScreen(page));
        } : null;
        return new GuiBuilder.Entry(LockIcons.iconFor(entry, lore), action);
    }
}
