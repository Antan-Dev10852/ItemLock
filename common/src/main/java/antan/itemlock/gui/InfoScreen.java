package antan.itemlock.gui;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.message.GuiMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.List;

public final class InfoScreen implements GuiScreen {
    @Override
    public Component title() {
        return GuiMessages.TITLE_INFO.get();
    }

    @Override
    public void build(GuiBuilder b) {
        ItemLockConfig c = ItemLock.configManager().config();
        b.set(10, Icons.named(Items.LEVER, Component.literal("General"), List.of(
                line("enabled", c.general.enabled), line("globalLocks", c.general.globalLocks),
                line("playerLocks", c.general.playerLocks))), null);
        b.set(12, Icons.named(Items.IRON_DOOR, Component.literal("Permissions"), List.of(
                line("adminBypass", c.permissions.adminBypass), line("bypassLevel", c.permissions.bypassLevel),
                line("managerLevel", c.permissions.managerLevel), line("moderatorLevel", c.permissions.moderatorLevel))), null);
        b.set(14, Icons.named(Items.IRON_BARS, Component.literal("Enforcement"), List.of(
                line("blockPickup", c.enforcement.blockPickup), line("blockCrafting", c.enforcement.blockCrafting),
                line("blockTransfer", c.enforcement.blockTransfer), line("blockUse", c.enforcement.blockUse),
                line("blockEquip", c.enforcement.blockEquip), line("blockDrop", c.enforcement.blockDrop),
                line("blockAttack", c.enforcement.blockAttack), line("blockMine", c.enforcement.blockMine),
                line("checkInventory", c.enforcement.checkInventory), line("checkEnderChest", c.enforcement.checkEnderChest),
                line("scanNestedContainers", c.enforcement.scanNestedContainers))), null);
        b.set(16, Icons.named(Items.CHEST, Component.literal("Confiscation"), List.of(
                line("mode", c.confiscation.mode), line("maxStoredStacksPerPlayer", c.confiscation.maxStoredStacksPerPlayer),
                line("autoDestroyAfterDays", c.confiscation.autoDestroyAfterDays), line("allowRestore", c.confiscation.allowRestore),
                line("allowClaim", c.confiscation.allowClaim), line("overflowAction", c.confiscation.overflowAction))), null);
        b.back(new MainScreen());
    }

    private static Component line(String name, Object value) {
        return GuiMessages.INFO_LINE.get(name, String.valueOf(value));
    }
}
