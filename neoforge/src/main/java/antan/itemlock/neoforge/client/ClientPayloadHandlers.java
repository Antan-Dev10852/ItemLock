package antan.itemlock.neoforge.client;

import antan.itemlock.client.ClientNetwork;
import antan.itemlock.network.OpenScreenPayload;
import antan.itemlock.network.ViewPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {
    }

    public static void onOpen(OpenScreenPayload payload, IPayloadContext context) {
        ClientNetwork.onOpen(payload);
    }

    public static void onView(ViewPayload payload, IPayloadContext context) {
        ClientNetwork.onView(payload);
    }
}
