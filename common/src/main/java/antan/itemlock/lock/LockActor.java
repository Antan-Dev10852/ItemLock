package antan.itemlock.lock;

import java.util.Objects;
import java.util.UUID;

public record LockActor(UUID uuid, String name) {
    public static final LockActor CONSOLE = new LockActor(null, "Console");

    public LockActor {
        Objects.requireNonNull(name, "name");
    }
}
