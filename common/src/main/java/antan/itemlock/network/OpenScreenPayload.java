package antan.itemlock.network;

import antan.itemlock.ItemLock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenScreenPayload(boolean manage, int view, String arg, String query) implements CustomPacketPayload {
    public static final Type<OpenScreenPayload> TYPE = new Type<>(ItemLock.id("open_screen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenScreenPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenScreenPayload::manage,
            ByteBufCodecs.VAR_INT, OpenScreenPayload::view,
            ByteBufCodecs.STRING_UTF8, OpenScreenPayload::arg,
            ByteBufCodecs.STRING_UTF8, OpenScreenPayload::query,
            OpenScreenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
