package antan.itemlock.config;

public final class ItemLockConfig {
    public General general = new General();
    public Permissions permissions = new Permissions();
    public Enforcement enforcement = new Enforcement();
    public Confiscation confiscation = new Confiscation();
    public Notifications notifications = new Notifications();
    public Advanced advanced = new Advanced();

    public static final class General {
        public boolean enabled = true;
        public boolean globalLocks = true;
        public boolean playerLocks = true;
        public boolean preferClientGui = true;
    }

    public static final class Permissions {
        public boolean adminBypass = true;
        public int bypassLevel = 2;
        public int managerLevel = 3;
        public int moderatorLevel = 2;
        public boolean usePermissionNodes = true;
    }

    public static final class Enforcement {
        public boolean blockPickup = true;
        public boolean blockCrafting = true;
        public boolean blockTransfer = true;
        public boolean blockDrop = true;
        public boolean blockUse = true;
        public boolean blockEquip = true;
        public boolean blockAttack = true;
        public boolean blockMine = true;
        public boolean checkInventory = true;
        public boolean checkEnderChest = true;
        public boolean checkContainers = true;
        public boolean moddedInventories = true;
        public boolean scanNestedContainers = true;
        public int fallbackScanIntervalTicks = 20;
    }

    public static final class Confiscation {
        public ConfiscationMode mode = ConfiscationMode.SECURE;
        public int maxStoredStacksPerPlayer = 512;
        public int autoDestroyAfterDays = 0;
        public boolean logging = true;
        public boolean allowRestore = true;
        public boolean allowClaim = true;
        public boolean claimNotice = true;
        public OverflowAction overflowAction = OverflowAction.DROP;
    }

    public static final class Advanced {
        public boolean tags = true;
        public boolean modWide = true;
        public boolean temporary = true;
        public boolean conditional = true;
        public boolean dimensionSpecific = true;
        public boolean variants = true;
        public boolean groups = true;
    }

    public static final class Notifications {
        public boolean players = true;
        public boolean administrators = true;
        public int cooldownSeconds = 5;
    }

    public ItemLockConfig validate() {
        if (general == null) {
            general = new General();
        }
        if (permissions == null) {
            permissions = new Permissions();
        }
        if (enforcement == null) {
            enforcement = new Enforcement();
        }
        if (advanced == null) {
            advanced = new Advanced();
        }
        if (confiscation == null) {
            confiscation = new Confiscation();
        }
        if (notifications == null) {
            notifications = new Notifications();
        }
        if (confiscation.mode == null) {
            confiscation.mode = ConfiscationMode.SECURE;
        }
        if (confiscation.overflowAction == null) {
            confiscation.overflowAction = OverflowAction.DROP;
        }
        permissions.bypassLevel = Math.clamp(permissions.bypassLevel, 1, 4);
        permissions.managerLevel = Math.clamp(permissions.managerLevel, 1, 4);
        permissions.moderatorLevel = Math.clamp(permissions.moderatorLevel, 1, 4);
        enforcement.fallbackScanIntervalTicks = Math.clamp(enforcement.fallbackScanIntervalTicks, 1, 1200);
        confiscation.maxStoredStacksPerPlayer = Math.clamp(confiscation.maxStoredStacksPerPlayer, 1, 10000);
        confiscation.autoDestroyAfterDays = Math.clamp(confiscation.autoDestroyAfterDays, 0, 3650);
        notifications.cooldownSeconds = Math.clamp(notifications.cooldownSeconds, 0, 3600);
        return this;
    }
}
