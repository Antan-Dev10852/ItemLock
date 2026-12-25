package antan.itemlock.gui;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

public final class GuiService {
    private GuiService() {
    }

    public static void open(ServerPlayer player, GuiScreen screen) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, ignored) -> GuiMenu.create(containerId, inventory, player, screen),
                screen.title()));
    }

    public static void openLater(ServerPlayer player, GuiScreen screen) {
        player.server.execute(() -> {
            if (player.server.getPlayerList().getPlayer(player.getUUID()) == player) {
                open(player, screen);
            }
        });
    }
}
