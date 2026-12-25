package antan.itemlock.gui;

import antan.itemlock.message.GuiMessages;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ItemPickerScreen implements GuiScreen {
    private static final String[] DURATIONS = {"", "30m", "1h", "1d", "7d", "30d"};
    private static final String[] ACTIONS = {"", "only:use,equip", "only:craft", "only:attack,mine", "only:equip", "only:drop,transfer"};

    private final PickerState state;

    public ItemPickerScreen(PickerState state) {
        this.state = state;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_PICKER.get();
    }

    @Override
    public void build(GuiBuilder b) {
        List<ResourceLocation> ids = BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> !id.equals(BuiltInRegistries.ITEM.getDefaultKey()))
                .sorted()
                .toList();
        String needle = state.query().toLowerCase(Locale.ROOT);
        List<String> conditions = new ArrayList<>();
        conditions.add("");
        b.player().server.levelKeys().forEach(level -> conditions.add("in " + level.location()));
        String options = String.join(" ", List.of(
                DURATIONS[state.duration()],
                conditions.get(Math.min(state.condition(), conditions.size() - 1)),
                ACTIONS[state.actions()])).trim().replaceAll("\\s+", " ");
        List<GuiBuilder.Entry> entries = new ArrayList<>();
        for (ResourceLocation id : ids) {
            if (!state.namespace().isEmpty() && !id.getNamespace().equals(state.namespace())) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            if (!needle.isEmpty() && !matches(id, item, needle)) {
                continue;
            }
            entries.add(entry(b, id, item, options));
        }
        b.paged(entries, state.page(), next -> new ItemPickerScreen(state.withPage(next)));
        controls(b, ids, conditions);
        b.back(state.back());
    }

    private GuiBuilder.Entry entry(GuiBuilder b, ResourceLocation id, Item item, String options) {
        List<Component> lore = List.of(Component.literal(id.toString()), GuiMessages.LORE_LOCK.get(),
                GuiMessages.LORE_PREVIEW.get());
        return new GuiBuilder.Entry(Icons.display(item, lore), (type, button) -> {
            if (state.mode() == PickerState.Mode.TAG) {
                GuiService.openLater(b.player(), new TagScreen(state, id, options, 0));
                return;
            }
            String target = switch (state.mode()) {
                case MOD -> id.getNamespace() + ":*";
                case EXCEPT -> "!" + id;
                default -> id.toString();
            };
            String spec = state.mode() == PickerState.Mode.EXCEPT || options.isEmpty() ? target : target + " " + options;
            if (button == 1) {
                b.run("itemlock preview " + state.command() + " " + spec);
                b.player().server.execute(b.player()::closeContainer);
            } else {
                b.run("itemlock " + state.command() + " add " + spec);
                GuiService.openLater(b.player(), state.back());
            }
        });
    }

    private void controls(GuiBuilder b, List<ResourceLocation> ids, List<String> conditions) {
        List<Component> cycle = List.of(GuiMessages.LORE_CYCLE.get());
        PickerState.Mode[] modes = PickerState.Mode.values();
        b.navigate(46, Icons.named(Items.COMPASS, GuiMessages.BTN_MODE.get(state.mode().name().toLowerCase(Locale.ROOT)), cycle),
                new ItemPickerScreen(state.withMode(modes[(state.mode().ordinal() + 1) % modes.length])));
        String duration = DURATIONS[state.duration()].isEmpty() ? "permanent" : DURATIONS[state.duration()];
        b.navigate(48, Icons.named(Items.CLOCK, GuiMessages.BTN_DURATION.get(duration), cycle),
                new ItemPickerScreen(state.withDuration((state.duration() + 1) % DURATIONS.length)));
        String actions = ACTIONS[state.actions()].isEmpty() ? "all" : ACTIONS[state.actions()].substring(5);
        b.navigate(50, Icons.named(Items.IRON_SWORD, GuiMessages.BTN_ACTIONS.get(actions), cycle),
                new ItemPickerScreen(state.withActions((state.actions() + 1) % ACTIONS.length)));
        List<String> namespaces = ids.stream().map(ResourceLocation::getNamespace).distinct().toList();
        int position = namespaces.indexOf(state.namespace());
        String nextNamespace = position + 1 < namespaces.size() ? namespaces.get(position + 1) : "";
        Component label = state.namespace().isEmpty() ? GuiMessages.FILTER_ALL.get() : Component.literal(state.namespace());
        b.navigate(51, Icons.named(Items.HOPPER, GuiMessages.BTN_FILTER.get(label), cycle),
                new ItemPickerScreen(state.withNamespace(nextNamespace)));
        int index = Math.min(state.condition(), conditions.size() - 1);
        Component condition = index == 0 ? GuiMessages.FILTER_ALL.get() : Component.literal(conditions.get(index).substring(3));
        b.navigate(52, Icons.named(Items.ENDER_PEARL, GuiMessages.BTN_DIMENSION.get(condition), cycle),
                new ItemPickerScreen(state.withCondition((index + 1) % conditions.size())));
    }

    private static boolean matches(ResourceLocation id, Item item, String needle) {
        if (id.toString().contains(needle)) {
            return true;
        }
        ItemStack stack = new ItemStack(item);
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(needle);
    }
}
