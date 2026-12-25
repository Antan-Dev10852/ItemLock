package antan.itemlock.enforcement;

import antan.itemlock.lock.LockAction;
import antan.itemlock.message.Messages;

public enum EnforcementAction {
    PICKUP(LockAction.PICKUP, Messages.ACTION_PICKUP),
    INSERT(LockAction.PICKUP, Messages.ACTION_INSERT),
    SLOT(LockAction.PICKUP, Messages.ACTION_SLOT),
    CRAFT(LockAction.CRAFT, Messages.ACTION_CRAFT),
    TRANSFER(LockAction.TRANSFER, Messages.ACTION_TRANSFER),
    USE(LockAction.USE, Messages.ACTION_USE),
    EQUIP(LockAction.EQUIP, Messages.ACTION_EQUIP),
    ATTACK(LockAction.ATTACK, Messages.ACTION_ATTACK),
    MINE(LockAction.MINE, Messages.ACTION_MINE),
    DROP(LockAction.DROP, Messages.ACTION_DROP);

    private final LockAction lockAction;
    private final Messages.Msg label;

    EnforcementAction(LockAction lockAction, Messages.Msg label) {
        this.lockAction = lockAction;
        this.label = label;
    }

    public LockAction lockAction() {
        return lockAction;
    }

    public Messages.Msg label() {
        return label;
    }
}
