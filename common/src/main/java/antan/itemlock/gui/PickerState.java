package antan.itemlock.gui;

import antan.itemlock.lock.LockHolder;

public record PickerState(LockHolder holder, String namespace, String query, Mode mode, int duration, int actions,
                          int condition, int page) {
    public enum Mode {
        ITEM,
        MOD,
        TAG,
        EXCEPT
    }

    public static PickerState of(LockHolder holder, String query) {
        return new PickerState(holder, "", query, Mode.ITEM, 0, 0, 0, 0);
    }

    PickerState withNamespace(String value) {
        return new PickerState(holder, value, query, mode, duration, actions, condition, 0);
    }

    PickerState withMode(Mode value) {
        return new PickerState(holder, namespace, query, value, duration, actions, condition, page);
    }

    PickerState withDuration(int value) {
        return new PickerState(holder, namespace, query, mode, value, actions, condition, page);
    }

    PickerState withActions(int value) {
        return new PickerState(holder, namespace, query, mode, duration, value, condition, page);
    }

    PickerState withCondition(int value) {
        return new PickerState(holder, namespace, query, mode, duration, actions, value, page);
    }

    PickerState withPage(int value) {
        return new PickerState(holder, namespace, query, mode, duration, actions, condition, value);
    }

    String command() {
        return switch (holder.scope()) {
            case GLOBAL -> "global";
            case PLAYER -> "player " + holder.name();
            case GROUP -> "group " + holder.name();
        };
    }

    GuiScreen back() {
        return switch (holder.scope()) {
            case GLOBAL -> new GlobalLocksScreen(0);
            case PLAYER -> new PlayerLocksScreen(holder.uuid(), holder.name(), 0);
            case GROUP -> new GroupScreen(holder.name(), 0);
        };
    }
}
