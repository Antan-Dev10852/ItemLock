package antan.itemlock.lock;

import net.minecraft.resources.ResourceLocation;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record ItemLockEntry(ResourceLocation item, LockActor creator, Instant createdAt, Instant expiresAt,
                            LockCondition condition, Set<LockAction> actions, String reason) {
    public ItemLockEntry {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(creator, "creator");
        Objects.requireNonNull(createdAt, "createdAt");
        actions = actions == null ? Set.of() : Set.copyOf(actions);
        reason = reason == null || reason.isBlank() ? null : reason;
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }

    public boolean restricts(LockAction action) {
        return actions.isEmpty() || actions.contains(action);
    }

    public String actionList() {
        return actions.stream().sorted().map(LockAction::key).collect(Collectors.joining(","));
    }
}
