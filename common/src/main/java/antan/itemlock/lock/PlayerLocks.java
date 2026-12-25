package antan.itemlock.lock;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;

public record PlayerLocks(String lastKnownName, Map<ResourceLocation, ItemLockEntry> locks) {
    public PlayerLocks {
        locks = Map.copyOf(locks);
    }
}
