package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.message.GuiMessages;
import antan.itemlock.storage.HistoryLog;
import antan.itemlock.storage.RecordFilter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HistoryScreen implements GuiScreen {
    private final UUID player;
    private final String name;
    private final String filter;
    private final int page;

    public HistoryScreen(UUID player, String name, String filter, int page) {
        this.player = player;
        this.name = name;
        this.filter = filter;
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_HISTORY.get(name);
    }

    @Override
    public void build(GuiBuilder b) {
        RecordFilter parsed = RecordFilter.parse(filter);
        List<HistoryLog.Event> events = ItemLock.history().map(log -> log.newestFirst().stream()
                .filter(event -> player == null || player.toString().equals(event.player()))
                .filter(event -> parsed.matches(event.playerName(), event.item(), event.time()))
                .toList()).orElse(List.of());
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        for (HistoryLog.Event event : events) {
            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal(Icons.shortTime(event.time())));
            if (event.item() != null) {
                lore.add(GuiMessages.LORE_STACK.get(event.item(), event.count()));
            }
            if (event.actor() != null) {
                lore.add(GuiMessages.LORE_ACTOR.get(event.actor()));
            }
            if (event.detail() != null && !event.detail().isEmpty()) {
                lore.add(Component.literal(event.detail()));
            }
            entries.add(new GuiBuilder.Entry(Icons.named(iconFor(event.type()), Component.literal(event.type()), lore), null));
        }
        b.paged(entries, page, next -> new HistoryScreen(player, name, filter, next));
        String date = DateFilters.current(filter);
        b.navigate(48, Icons.named(Items.CLOCK, GuiMessages.BTN_FILTER_DATE.get(date.isEmpty() ? "all" : date.substring(6)),
                        List.of(Component.literal(filter), GuiMessages.LORE_CYCLE.get())),
                new HistoryScreen(player, name, DateFilters.next(filter), 0));
        b.back(new PlayersScreen(PlayersScreen.Mode.HISTORY, "", 0));
    }

    private static Item iconFor(String type) {
        return switch (type) {
            case "LOCK_ADDED" -> Items.IRON_BARS;
            case "LOCK_REMOVED" -> Items.LIME_DYE;
            case "CONFISCATED" -> Items.CHEST;
            case "DELETED", "DESTROYED", "AUTO_DESTROYED" -> Items.TNT;
            case "RESTORED", "TAKEN", "CLAIMED" -> Items.EMERALD;
            case "DROPPED" -> Items.HOPPER;
            default -> Items.PAPER;
        };
    }
}
