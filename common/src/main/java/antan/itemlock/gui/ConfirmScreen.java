package antan.itemlock.gui;

import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.List;

public final class ConfirmScreen implements GuiScreen {
    private final String command;
    private final GuiScreen back;

    public ConfirmScreen(String command, GuiScreen back) {
        this.command = command;
        this.back = back;
    }

    @Override
    public Component title() {
        return GuiMessages.TITLE_CONFIRM.get();
    }

    @Override
    public void build(GuiBuilder b) {
        b.set(20, Icons.named(Items.TNT, GuiMessages.BTN_CONFIRM.get(), List.of(Component.literal(command))), (type, button) -> {
            b.run(command);
            GuiService.openLater(b.player(), back);
        });
        b.navigate(24, Icons.named(Items.ARROW, GuiMessages.BTN_CANCEL.get(), List.of()), back);
    }
}
