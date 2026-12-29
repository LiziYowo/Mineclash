package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.CardCollection;

/** 服务端 → 客户端：同步玩家当前圣水值（0-10，可为小数）。 */
public record SyncElixirPayload(double elixir) implements CustomPacketPayload {
    public static final Type<SyncElixirPayload> TYPE = new Type<>(MineClash.prefix("sync_elixir"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncElixirPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeDouble(payload.elixir()),
            buf -> new SyncElixirPayload(buf.readDouble())
    );

    public SyncElixirPayload {
        if (!Double.isFinite(elixir)) elixir = 0.0D;
        elixir = Math.max(0.0D, Math.min(CardCollection.ELIXIR_MAX, elixir));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
