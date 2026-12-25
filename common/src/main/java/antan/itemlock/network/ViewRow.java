package antan.itemlock.network;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;

import java.util.List;

public record ViewRow(String id, String item, String title, List<String> lines) {
    public static final StreamCodec<ByteBuf, ViewRow> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ViewRow::id,
            ByteBufCodecs.STRING_UTF8, ViewRow::item,
            ByteBufCodecs.STRING_UTF8, ViewRow::title,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8)), ViewRow::lines,
            ViewRow::new);
}
