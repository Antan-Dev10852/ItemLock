package antan.itemlock.client;

import antan.itemlock.network.ActionPayload;
import antan.itemlock.network.HelloPayload;
import antan.itemlock.network.OpenScreenPayload;
import antan.itemlock.network.RequestViewPayload;
import antan.itemlock.network.ServerNetwork;
import antan.itemlock.network.ViewIds;
import antan.itemlock.network.ViewPayload;
import net.minecraft.client.Minecraft;

public final class ClientNetwork {
    private static ClientPlatform platform;

    private ClientNetwork() {
    }

    public static void init(ClientPlatform clientPlatform) {
        platform = clientPlatform;
    }

    public static void sendHello() {
        if (platform != null) {
            platform.sendToServer(new HelloPayload(ServerNetwork.PROTOCOL));
        }
    }

    public static void requestView(RequestViewPayload payload) {
        if (platform != null) {
            platform.sendToServer(payload);
        }
    }

    public static void sendAction(ActionPayload payload) {
        if (platform != null) {
            platform.sendToServer(payload);
        }
    }

    public static void onOpen(OpenScreenPayload payload) {
        boolean picker = payload.view() == ViewIds.PICKER;
        int view = picker ? ViewIds.GLOBAL : payload.view();
        boolean records = view == ViewIds.CONFISCATED || view == ViewIds.HISTORY;
        String name = view == ViewIds.PLAYER ? payload.query() : "*";
        String filter = records ? payload.query() : "";
        String search = picker ? payload.query() : "";
        Minecraft.getInstance().setScreen(new ItemLockScreen(payload.manage(), view, payload.arg(), name, filter, picker, search));
    }

    public static void onView(ViewPayload payload) {
        if (Minecraft.getInstance().screen instanceof ItemLockScreen screen) {
            screen.setView(payload);
        }
    }
}
