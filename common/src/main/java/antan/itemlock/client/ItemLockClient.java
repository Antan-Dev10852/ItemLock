package antan.itemlock.client;

import antan.itemlock.ItemLock;

public final class ItemLockClient {
    private static boolean initialized;

    private ItemLockClient() {
    }

    public static void init(ClientPlatform platform) {
        if (initialized) {
            return;
        }
        initialized = true;
        ClientNetwork.init(platform);
        ItemLock.LOGGER.info("Initializing Item Lock client features");
    }
}
