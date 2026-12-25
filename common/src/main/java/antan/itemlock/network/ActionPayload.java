package antan.itemlock.network;

import antan.itemlock.ItemLock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ActionPayload(int action, String first, String second, RequestViewPayload refresh) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(ItemLock.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.action());
                buffer.writeUtf(payload.first(), 256);
                buffer.writeUtf(payload.second(), 512);
                RequestViewPayload.CODEC.encode(buffer, payload.refresh());
            },
            buffer -> new ActionPayload(buffer.readVarInt(), buffer.readUtf(256), buffer.readUtf(512),
                    RequestViewPayload.CODEC.decode(buffer)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
