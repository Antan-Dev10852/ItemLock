package antan.itemlock.network;

import antan.itemlock.ItemLock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public record ViewPayload(RequestViewPayload request, boolean manage, int pages, List<ViewRow> rows)
        implements CustomPacketPayload {
    public static final int PAGE_ROWS = 6;
    public static final Type<ViewPayload> TYPE = new Type<>(ItemLock.id("view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ViewPayload> CODEC = StreamCodec.composite(
            RequestViewPayload.CODEC, ViewPayload::request,
            ByteBufCodecs.BOOL, ViewPayload::manage,
            ByteBufCodecs.VAR_INT, ViewPayload::pages,
            ViewRow.CODEC.apply(ByteBufCodecs.list(PAGE_ROWS)), ViewPayload::rows,
            ViewPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
