package antan.itemlock.api;

import antan.itemlock.enforcement.ItemLockEnforcer;
import antan.itemlock.lock.LockMatch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ItemLockApi {
    private static final List<InventoryProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    private ItemLockApi() {
    }

    public static void registerInventoryProvider(InventoryProvider provider) {
        PROVIDERS.add(Objects.requireNonNull(provider, "provider"));
    }

    public static List<InventoryProvider> inventoryProviders() {
        return PROVIDERS;
    }

    public static Optional<LockMatch> findLock(ServerPlayer player, ItemStack stack) {
        return ItemLockEnforcer.match(player, stack);
    }

    public static SlotRef containerSlot(Container container, int slot) {
        return new SlotRef() {
            @Override
            public ItemStack get() {
                return container.getItem(slot);
            }

            @Override
            public void clear() {
                container.setItem(slot, ItemStack.EMPTY);
            }
        };
    }
}
