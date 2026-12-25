package antan.itemlock.network;

import antan.itemlock.ItemLock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RequestViewPayload(int view, String arg, String filter, int page) implements CustomPacketPayload {
    public static final Type<RequestViewPayload> TYPE = new Type<>(ItemLock.id("request_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestViewPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RequestViewPayload::view,
            ByteBufCodecs.STRING_UTF8, RequestViewPayload::arg,
            ByteBufCodecs.STRING_UTF8, RequestViewPayload::filter,
            ByteBufCodecs.VAR_INT, RequestViewPayload::page,
            RequestViewPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
