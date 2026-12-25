package antan.itemlock.gui;

import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.List;

public final class MainScreen implements GuiScreen {
    @Override
    public Component title() {
        return GuiMessages.TITLE_MAIN.get();
    }

    @Override
    public void build(GuiBuilder b) {
        List<Component> open = List.of(GuiMessages.LORE_OPEN.get());
        b.navigate(10, Icons.named(Items.BARRIER, GuiMessages.BTN_GLOBAL.get(), open), new GlobalLocksScreen(0));
        b.navigate(12, Icons.named(Items.PLAYER_HEAD, GuiMessages.BTN_PLAYERS.get(), open), new PlayersScreen(PlayersScreen.Mode.LOCKS, "", 0));
        b.navigate(14, Icons.named(Items.CHEST, GuiMessages.BTN_CONFISCATED.get(), open), new ConfiscatedScreen("", 0));
        b.navigate(16, Icons.named(Items.WRITABLE_BOOK, GuiMessages.BTN_HISTORY.get(), open), new PlayersScreen(PlayersScreen.Mode.HISTORY, "", 0));
        b.navigate(29, Icons.named(Items.BUNDLE, GuiMessages.BTN_GROUPS.get(), open), new GroupsScreen(0));
        b.navigate(33, Icons.named(Items.COMPARATOR, GuiMessages.BTN_INFO.get(), open), new InfoScreen());
    }
}
