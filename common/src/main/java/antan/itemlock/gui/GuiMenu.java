package antan.itemlock.gui;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class GuiMenu extends ChestMenu {
    private final Map<Integer, GuiAction> actions = new HashMap<>();
    private final SimpleContainer content;

    private GuiMenu(int containerId, Inventory inventory, SimpleContainer content) {
        super(MenuType.GENERIC_9x6, containerId, inventory, content, 6);
        this.content = content;
    }

    public static GuiMenu create(int containerId, Inventory inventory, ServerPlayer player, GuiScreen screen) {
        GuiMenu menu = new GuiMenu(containerId, inventory, new SimpleContainer(GuiBuilder.SIZE));
        screen.build(new GuiBuilder(menu, player));
        return menu;
    }

    void put(int slot, ItemStack icon, GuiAction action) {
        content.setItem(slot, icon);
        if (action != null) {
            actions.put(slot, action);
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < GuiBuilder.SIZE && clickType != ClickType.QUICK_CRAFT && clickType != ClickType.PICKUP_ALL) {
            GuiAction action = actions.get(slotId);
            if (action != null) {
                action.run(clickType, button);
            }
        }
        sendAllDataToRemote();
    }
}
