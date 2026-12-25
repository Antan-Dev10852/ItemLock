package antan.itemlock.gui;

import antan.itemlock.message.GuiMessages;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

public final class TagScreen implements GuiScreen {
    private final PickerState state;
    private final ResourceLocation item;
    private final String options;
    private final int page;

    public TagScreen(PickerState state, ResourceLocation item, String options, int page) {
        this.state = state;
        this.item = item;
        this.options = options;
        this.page = page;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_TAGS.get();
    }

    @Override
    public void build(GuiBuilder b) {
        Item selected = BuiltInRegistries.ITEM.get(item);
        List<GuiBuilder.Entry> entries = BuiltInRegistries.ITEM.wrapAsHolder(selected).tags()
                .map(TagKey::location)
                .sorted()
                .map(tag -> {
                    String spec = "#" + tag + (options.isEmpty() ? "" : " " + options);
                    return new GuiBuilder.Entry(Icons.named(Items.NAME_TAG, Component.literal("#" + tag),
                            List.of(GuiMessages.LORE_LOCK.get(), GuiMessages.LORE_PREVIEW.get())), (type, button) -> {
                        if (button == 1) {
                            b.run("itemlock preview " + state.command() + " " + spec);
                            b.player().server.execute(b.player()::closeContainer);
                        } else {
                            b.run("itemlock " + state.command() + " add " + spec);
                            GuiService.openLater(b.player(), state.back());
                        }
                    });
                })
                .toList();
        b.paged(entries, page, next -> new TagScreen(state, item, options, next));
        b.back(new ItemPickerScreen(state));
    }
}
