package antan.itemlock.gui;

import net.minecraft.network.chat.Component;

public interface GuiScreen {
    Component title();

    void build(GuiBuilder builder);
}
