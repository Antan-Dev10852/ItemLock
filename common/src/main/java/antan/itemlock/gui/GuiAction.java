package antan.itemlock.gui;

import net.minecraft.world.inventory.ClickType;

@FunctionalInterface
public interface GuiAction {
    void run(ClickType type, int button);
}
