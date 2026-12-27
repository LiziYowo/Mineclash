package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;

/**
 * 服务端 → 客户端：女巫魔法球在真实命中点爆炸的特效。
 *
 * <p>位置在服务端命中检测时确定，避免客户端用旧位置播放爆炸特效造成“在目标前方提前爆炸”。</p>
 */
public record MagicBallExplosionPayload(float x, float y, float z, float radius, boolean evolved)
        implements CustomPacketPayload {

    public static final Type<MagicBallExplosionPayload> TYPE =
            new Type<>(MineClash.prefix("magic_ball_explosion"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MagicBallExplosionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, MagicBallExplosionPayload::x,
                    ByteBufCodecs.FLOAT, MagicBallExplosionPayload::y,
                    ByteBufCodecs.FLOAT, MagicBallExplosionPayload::z,
                    ByteBufCodecs.FLOAT, MagicBallExplosionPayload::radius,
                    ByteBufCodecs.BOOL, MagicBallExplosionPayload::evolved,
                    MagicBallExplosionPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
