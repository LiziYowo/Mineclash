package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;

/**
 * 服务端 → 客户端：电击车命中瞬间的命中特效。
 *
 * <p>独立于电弧，收取时快照目标中心与体积，特效在原地播完，即便目标随后死亡也不中断。</p>
 *
 * @param sourceId  来源实体 id（电击车），用来把命中点从体心修正到电流与目标身体的接触点
 * @param targetId  目标实体 id，用来取命中点与体积（大体型炸得更大）
 * @param sizeScale 整体尺寸缩放（越接近 1 越大）
 * @param lifeTicks 存活 tick 数
 */
public record ZapImpactPayload(int sourceId, int targetId, float sizeScale, int lifeTicks) implements CustomPacketPayload {

    public static final Type<ZapImpactPayload> TYPE = new Type<>(MineClash.prefix("zap_impact"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ZapImpactPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ZapImpactPayload::sourceId,
                    ByteBufCodecs.VAR_INT, ZapImpactPayload::targetId,
                    ByteBufCodecs.FLOAT, ZapImpactPayload::sizeScale,
                    ByteBufCodecs.VAR_INT, ZapImpactPayload::lifeTicks,
                    ZapImpactPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
