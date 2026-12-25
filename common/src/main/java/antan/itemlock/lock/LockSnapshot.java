package antan.itemlock.lock;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.UUID;

public record LockSnapshot(Map<ResourceLocation, ItemLockEntry> global, Map<UUID, PlayerLocks> players,
                           Map<String, LockGroup> groups) {
    public static final LockSnapshot EMPTY = new LockSnapshot(Map.of(), Map.of(), Map.of());

    public LockSnapshot {
        global = Map.copyOf(global);
        players = Map.copyOf(players);
        groups = Map.copyOf(groups);
    }

    public boolean isEmpty() {
        return global.isEmpty() && players.isEmpty() && groups.values().stream().allMatch(group -> group.locks().isEmpty());
    }
}
