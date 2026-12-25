package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.message.GuiMessages;
import antan.itemlock.recovery.RecoveryService;
import antan.itemlock.storage.ConfiscationStore.ConfiscatedItem;
import antan.itemlock.storage.RecordFilter;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ConfiscatedScreen implements GuiScreen {
    private static final GuiBuilder.Entry PLACEHOLDER = new GuiBuilder.Entry(ItemStack.EMPTY, null);

    private final String filter;
    private final int page;

    public ConfiscatedScreen(String filter, int page) {
        this.filter = filter;
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_CONFISCATED.get();
    }

    @Override
    public void build(GuiBuilder b) {
        HolderLookup.Provider registries = b.player().registryAccess();
        List<ConfiscatedItem> stored = ItemLock.confiscations().map(store -> store.items()).orElse(List.of());
        RecordFilter parsed = RecordFilter.parse(filter);
        List<ConfiscatedItem> all = new ArrayList<>(stored.stream()
                .filter(item -> parsed.matches(item.ownerName(), item.item(), item.confiscatedAt()))
                .toList());
        java.util.Collections.reverse(all);
        int current = Math.clamp(page, 0, Math.max(0, (all.size() - 1) / GuiBuilder.PAGE_SIZE));
        int from = current * GuiBuilder.PAGE_SIZE;
        int to = Math.min(from + GuiBuilder.PAGE_SIZE, all.size());
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        for (int index = 0; index < all.size(); index++) {
            entries.add(index >= from && index < to ? entry(b, registries, all.get(index)) : PLACEHOLDER);
        }
        b.paged(entries, current, next -> new ConfiscatedScreen(filter, next));
        controls(b, stored);
        b.back(new MainScreen());
    }

    private void controls(GuiBuilder b, List<ConfiscatedItem> stored) {
        List<String> owners = new ArrayList<>();
        owners.add("");
        stored.stream().map(item -> "player:" + item.ownerName().toLowerCase(Locale.ROOT)).distinct().sorted().forEach(owners::add);
        String owner = java.util.Arrays.stream(filter.split(" ")).filter(token -> token.startsWith("player:")).findFirst().orElse("");
        String nextOwner = owners.get((owners.indexOf(owner) + 1) % owners.size());
        List<Component> lore = List.of(Component.literal(filter), GuiMessages.LORE_CYCLE.get());
        b.navigate(46, Icons.named(Items.PLAYER_HEAD, GuiMessages.BTN_FILTER_PLAYER.get(owner.isEmpty() ? "all" : owner.substring(7)), lore),
                new ConfiscatedScreen(DateFilters.replace(filter, "player:", nextOwner), 0));
        String date = DateFilters.current(filter);
        b.navigate(48, Icons.named(Items.CLOCK, GuiMessages.BTN_FILTER_DATE.get(date.isEmpty() ? "all" : date.substring(6)), lore),
                new ConfiscatedScreen(DateFilters.next(filter), 0));
    }

    private GuiBuilder.Entry entry(GuiBuilder b, HolderLookup.Provider registries, ConfiscatedItem item) {
        String shortId = item.id().substring(0, Math.min(8, item.id().length()));
        List<Component> lore = new ArrayList<>();
        lore.add(GuiMessages.LORE_OWNER.get(item.ownerName()));
        lore.add(GuiMessages.LORE_SCOPE.get(item.scope().toLowerCase(Locale.ROOT)));
        lore.add(GuiMessages.LORE_CREATED.get(Icons.shortTime(item.confiscatedAt())));
        lore.add(GuiMessages.LORE_ID.get(shortId));
        if (b.canManage()) {
            lore.add(GuiMessages.LORE_RESTORE.get());
            lore.add(GuiMessages.LORE_TAKE.get());
            lore.add(GuiMessages.LORE_DESTROY.get());
        }
        ItemStack icon = RecoveryService.parse(registries, item).map(stack -> Icons.display(stack, lore))
                .orElseGet(() -> Icons.named(Items.BARRIER, Component.literal(item.item()), lore));
        GuiAction action = b.canManage() ? (type, button) -> {
            String base = "itemlock confiscated ";
            ConfiscatedScreen again = new ConfiscatedScreen(filter, page);
            if (type == ClickType.QUICK_MOVE && button == 1) {
                GuiService.openLater(b.player(), new ConfirmScreen(base + "destroy " + shortId + " confirm", again));
                return;
            }
            b.run(base + (type == ClickType.QUICK_MOVE ? "take " : "restore ") + shortId);
            GuiService.openLater(b.player(), again);
        } : null;
        return new GuiBuilder.Entry(icon, action);
    }
}
