package antan.itemlock.lock;

import java.util.Locale;
import java.util.Optional;

public enum LockAction {
    POSSESS,
    PICKUP,
    CRAFT,
    TRANSFER,
    USE,
    EQUIP,
    ATTACK,
    MINE,
    DROP;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<LockAction> parse(String text) {
        for (LockAction action : values()) {
            if (action != POSSESS && action.key().equals(text)) {
                return Optional.of(action);
            }
        }
        return Optional.empty();
    }
}
