package antan.itemlock.gui;

import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.message.GuiMessages;
import antan.itemlock.message.Messages;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

final class LockIcons {
    private LockIcons() {
    }

    static List<Component> describe(ItemLockEntry entry, boolean manage) {
        List<Component> lore = new ArrayList<>();
        lore.add(GuiMessages.LORE_BY.get(entry.creator().name()));
        lore.add(GuiMessages.LORE_CREATED.get(Icons.shortTime(entry.createdAt().toString())));
        lore.add(entry.expiresAt() == null ? GuiMessages.LORE_PERMANENT.get()
                : GuiMessages.LORE_EXPIRES.get(Icons.shortTime(entry.expiresAt().toString())));
        if (entry.condition() != null) {
            lore.add(Messages.ENTRY_CONDITION.get(entry.condition().serialize()));
        }
        if (!entry.actions().isEmpty()) {
            lore.add(Messages.ENTRY_ACTIONS.get(entry.actionList()));
        }
        if (entry.reason() != null) {
            lore.add(Messages.REASON.get(entry.reason()));
        }
        if (manage) {
            lore.add(GuiMessages.LORE_UNLOCK.get());
        }
        return lore;
    }

    static ItemStack iconFor(ItemLockEntry entry, List<Component> lore) {
        ResourceLocation key = entry.item();
        Component label = Component.literal(LockTargets.display(key));
        if (LockTargets.isTag(key)) {
            return Icons.named(Items.NAME_TAG, label, lore);
        }
        if (LockTargets.isMod(key)) {
            return Icons.named(Items.ENDER_CHEST, label, lore);
        }
        Item item = BuiltInRegistries.ITEM.get(LockTargets.iconItem(key));
        if (item == Items.AIR) {
            List<Component> unknown = new ArrayList<>(lore);
            unknown.add(0, GuiMessages.LORE_UNKNOWN_ITEM.get());
            return Icons.named(Items.BARRIER, label, unknown);
        }
        return LockTargets.isItem(key) ? Icons.display(item, lore) : Icons.named(item, label, lore);
    }
}
