package antan.itemlock.fabric;

import antan.itemlock.ItemLock;
import antan.itemlock.api.InventoryProvider;
import antan.itemlock.api.ItemLockApi;
import antan.itemlock.api.SlotCollector;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Optional;

final class TrinketsInventoryProvider implements InventoryProvider {
    private boolean failed;

    @Override
    public void collect(ServerPlayer player, SlotCollector collector) {
        if (failed) {
            return;
        }
        try {
            Class<?> api = Class.forName("dev.emi.trinkets.api.TrinketsApi");
            Object optional = api.getMethod("getTrinketComponent", LivingEntity.class).invoke(null, player);
            if (!(optional instanceof Optional<?> component) || component.isEmpty()) {
                return;
            }
            Class<?> type = Class.forName("dev.emi.trinkets.api.TrinketComponent");
            Object equipped = type.getMethod("getAllEquipped").invoke(component.get());
            if (!(equipped instanceof List<?> entries)) {
                return;
            }
            for (Object entry : entries) {
                if (entry instanceof Tuple<?, ?> tuple) {
                    Object reference = tuple.getA();
                    Object inventory = reference.getClass().getMethod("inventory").invoke(reference);
                    Object index = reference.getClass().getMethod("index").invoke(reference);
                    if (inventory instanceof Container container && index instanceof Integer slot) {
                        collector.add("trinkets", ItemLockApi.containerSlot(container, slot));
                    }
                }
            }
        } catch (ReflectiveOperationException exception) {
            failed = true;
            ItemLock.LOGGER.error("Could not read Trinkets slots, Trinkets support is disabled", exception);
        }
    }
}
