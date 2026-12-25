package antan.itemlock.api;

import net.minecraft.server.level.ServerPlayer;

public interface InventoryProvider {
    void collect(ServerPlayer player, SlotCollector collector);
}
