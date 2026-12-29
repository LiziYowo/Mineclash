package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;

/** 客户端 → 服务端：释放当前选中的卡牌。 */
public record CastCardPayload(ResourceLocation card) implements CustomPacketPayload {
    public static final Type<CastCardPayload> TYPE = new Type<>(MineClash.prefix("cast_card"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CastCardPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeResourceLocation(payload.card()),
            buf -> new CastCardPayload(buf.readResourceLocation())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
