package antan.itemlock.lock;

import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public record LockGroup(String name, Map<ResourceLocation, ItemLockEntry> locks, Map<UUID, String> members) {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1,24}");

    public LockGroup {
        locks = Map.copyOf(locks);
        members = Map.copyOf(members);
    }

    public static boolean isValidName(String name) {
        return NAME.matcher(name).matches();
    }

    public LockGroup withLocks(Map<ResourceLocation, ItemLockEntry> updated) {
        return new LockGroup(name, updated, members);
    }

    public LockGroup withMember(UUID uuid, String playerName) {
        Map<UUID, String> updated = new HashMap<>(members);
        updated.put(uuid, playerName);
        return new LockGroup(name, locks, updated);
    }

    public LockGroup withoutMember(UUID uuid) {
        Map<UUID, String> updated = new HashMap<>(members);
        updated.remove(uuid);
        return new LockGroup(name, locks, updated);
    }
}
