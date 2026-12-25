package antan.itemlock.network;

import antan.itemlock.ItemLock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HelloPayload(int protocol) implements CustomPacketPayload {
    public static final Type<HelloPayload> TYPE = new Type<>(ItemLock.id("hello"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HelloPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, HelloPayload::protocol, HelloPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
