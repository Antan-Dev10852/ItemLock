package antan.itemlock.neoforge;

import antan.itemlock.ItemLock;
import antan.itemlock.api.InventoryProvider;
import antan.itemlock.api.SlotCollector;
import antan.itemlock.api.SlotRef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.Optional;

final class CuriosInventoryProvider implements InventoryProvider {
    private boolean failed;

    @Override
    public void collect(ServerPlayer player, SlotCollector collector) {
        if (failed) {
            return;
        }
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Object optional = api.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, player);
            if (!(optional instanceof Optional<?> inventory) || inventory.isEmpty()) {
                return;
            }
            Class<?> type = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Object equipped = type.getMethod("getEquippedCurios").invoke(inventory.get());
            if (equipped instanceof IItemHandlerModifiable handler) {
                for (int index = 0; index < handler.getSlots(); index++) {
                    collector.add("curios", slot(handler, index));
                }
            }
        } catch (ReflectiveOperationException exception) {
            failed = true;
            ItemLock.LOGGER.error("Could not read Curios slots, Curios support is disabled", exception);
        }
    }

    private static SlotRef slot(IItemHandlerModifiable handler, int index) {
        return new SlotRef() {
            @Override
            public ItemStack get() {
                return handler.getStackInSlot(index);
            }

            @Override
            public void clear() {
                handler.setStackInSlot(index, ItemStack.EMPTY);
            }
        };
    }
}
