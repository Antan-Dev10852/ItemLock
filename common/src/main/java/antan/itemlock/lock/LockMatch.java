package antan.itemlock.lock;

public record LockMatch(LockScope scope, ItemLockEntry entry, String source) {
}
