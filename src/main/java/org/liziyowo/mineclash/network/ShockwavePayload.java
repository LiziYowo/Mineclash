package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;

/**
 * 服务端 → 客户端：超级骑士等「砸地」攻击落地的白色冲击波。
 *
 * <p>位置与半径在发送时快照，客户端在原地播放一圈扩散、淡出的气浪，不随实体移动。</p>
 *
 * @param x         命中点 x
 * @param y         命中点 y（一般取砸地者脚底高度）
 * @param z         命中点 z
 * @param maxRadius 冲击波扩散到的最大半径（格）
 * @param lifeTicks 冲击波存活 tick 数
 */
public record ShockwavePayload(float x, float y, float z, float maxRadius, int lifeTicks)
        implements CustomPacketPayload {

    public static final Type<ShockwavePayload> TYPE = new Type<>(MineClash.prefix("shockwave"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShockwavePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, ShockwavePayload::x,
                    ByteBufCodecs.FLOAT, ShockwavePayload::y,
                    ByteBufCodecs.FLOAT, ShockwavePayload::z,
                    ByteBufCodecs.FLOAT, ShockwavePayload::maxRadius,
                    ByteBufCodecs.VAR_INT, ShockwavePayload::lifeTicks,
                    ShockwavePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
