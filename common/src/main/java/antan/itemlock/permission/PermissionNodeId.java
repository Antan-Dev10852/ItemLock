package antan.itemlock.permission;

public enum PermissionNodeId {
    VIEW("view"),
    MANAGE("manage"),
    BYPASS("bypass"),
    CLAIM("claim");

    private final String path;

    PermissionNodeId(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }

    public int defaultLevel() {
        return switch (this) {
            case VIEW -> PermissionService.levels().moderatorLevel;
            case MANAGE -> PermissionService.levels().managerLevel;
            case BYPASS -> PermissionService.levels().bypassLevel;
            case CLAIM -> 0;
        };
    }
}
