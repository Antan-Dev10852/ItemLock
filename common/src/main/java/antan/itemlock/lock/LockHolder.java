package antan.itemlock.lock;

import java.util.UUID;

public record LockHolder(LockScope scope, UUID uuid, String name) {
    public static final LockHolder GLOBAL = new LockHolder(LockScope.GLOBAL, null, "global");

    public static LockHolder player(UUID uuid, String name) {
        return new LockHolder(LockScope.PLAYER, uuid, name);
    }

    public static LockHolder group(String name) {
        return new LockHolder(LockScope.GROUP, null, name);
    }
}
