package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;

/**
 * 服务端 → 客户端：电击车命中瞬间的电弧视觉。
 *
 * <p>只带实体 id，电弧按 id 实时取双方插值位置来画；命中点的电光另由
 * {@link ZapImpactPayload} 负责。</p>
 *
 * @param sourceId  电弧源（电击车）实体 id
 * @param targetId  电弧目标实体 id
 * @param lifeTicks 电弧存活 tick 数
 * @param width     主干光晕层宽度（格），其余两层与分叉按比例派生
 */
public record ZapBoltPayload(int sourceId, int targetId, int lifeTicks, float width) implements CustomPacketPayload {

    public static final Type<ZapBoltPayload> TYPE = new Type<>(MineClash.prefix("zap_bolt"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ZapBoltPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ZapBoltPayload::sourceId,
                    ByteBufCodecs.VAR_INT, ZapBoltPayload::targetId,
                    ByteBufCodecs.VAR_INT, ZapBoltPayload::lifeTicks,
                    ByteBufCodecs.FLOAT, ZapBoltPayload::width,
                    ZapBoltPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
