package antan.itemlock.neoforge;

import antan.itemlock.api.InventoryProvider;
import antan.itemlock.api.SlotCollector;
import antan.itemlock.api.SlotRef;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

final class ItemHandlerInventoryProvider implements InventoryProvider {
    @Override
    public void collect(ServerPlayer player, SlotCollector collector) {
        for (int index = 0; index < player.getInventory().getContainerSize(); index++) {
            ItemStack holder = player.getInventory().getItem(index);
            if (holder.isEmpty() || holder.has(DataComponents.CONTAINER) || holder.has(DataComponents.BUNDLE_CONTENTS)) {
                continue;
            }
            IItemHandler handler = holder.getCapability(Capabilities.ItemHandler.ITEM);
            if (handler == null) {
                continue;
            }
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stored = handler.getStackInSlot(slot);
                if (!stored.isEmpty() && !handler.extractItem(slot, 1, true).isEmpty()) {
                    collector.add("backpack", slot(handler, slot));
                }
            }
        }
    }

    private static SlotRef slot(IItemHandler handler, int slot) {
        return new SlotRef() {
            @Override
            public ItemStack get() {
                return handler.getStackInSlot(slot).copy();
            }

            @Override
            public void clear() {
                int remaining = handler.getStackInSlot(slot).getCount();
                while (remaining > 0) {
                    int taken = handler.extractItem(slot, remaining, false).getCount();
                    if (taken <= 0) {
                        return;
                    }
                    remaining -= taken;
                }
            }
        };
    }
}
