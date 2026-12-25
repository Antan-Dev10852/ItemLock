package antan.itemlock.gui;

import antan.itemlock.message.GuiMessages;
import antan.itemlock.permission.PermissionService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.IntFunction;

public final class GuiBuilder {
    public static final int SIZE = 54;
    public static final int PAGE_SIZE = 45;
    private static final int PREVIOUS = 45;
    private static final int PAGE_INFO = 47;
    private static final int BACK = 49;
    private static final int NEXT = 53;

    private final GuiMenu menu;
    private final ServerPlayer player;
    private final boolean manage;

    GuiBuilder(GuiMenu menu, ServerPlayer player) {
        this.menu = menu;
        this.player = player;
        this.manage = PermissionService.canManage(player.createCommandSourceStack());
        for (int slot = PAGE_SIZE; slot < SIZE; slot++) {
            menu.put(slot, Icons.named(Items.GRAY_STAINED_GLASS_PANE, Component.literal(" "), List.of()), null);
        }
    }

    public ServerPlayer player() {
        return player;
    }

    public boolean canManage() {
        return manage;
    }

    public void set(int slot, ItemStack icon, GuiAction action) {
        menu.put(slot, icon, action);
    }

    public void navigate(int slot, ItemStack icon, GuiScreen target) {
        menu.put(slot, icon, (type, button) -> GuiService.openLater(player, target));
    }

    public void back(GuiScreen target) {
        navigate(BACK, Icons.named(Items.ARROW, GuiMessages.BTN_BACK.get(), List.of()), target);
    }

    public void run(String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
    }

    public void paged(List<Entry> entries, int page, IntFunction<GuiScreen> screenForPage) {
        int pages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.clamp(page, 0, pages - 1);
        int start = current * PAGE_SIZE;
        for (int index = 0; index < PAGE_SIZE && start + index < entries.size(); index++) {
            Entry entry = entries.get(start + index);
            menu.put(index, entry.icon(), entry.action());
        }
        menu.put(PAGE_INFO, Icons.named(Items.PAPER, GuiMessages.PAGE.get(current + 1, pages), List.of()), null);
        if (current > 0) {
            navigate(PREVIOUS, Icons.named(Items.SPECTRAL_ARROW, GuiMessages.BTN_PREVIOUS.get(), List.of()), screenForPage.apply(current - 1));
        }
        if (current < pages - 1) {
            navigate(NEXT, Icons.named(Items.SPECTRAL_ARROW, GuiMessages.BTN_NEXT.get(), List.of()), screenForPage.apply(current + 1));
        }
    }

    public record Entry(ItemStack icon, GuiAction action) {
    }
}
