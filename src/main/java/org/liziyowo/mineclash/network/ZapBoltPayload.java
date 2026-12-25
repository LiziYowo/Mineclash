package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;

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
public record ZapBoltPayload(int sourceId, int targetId, int lifeTicks, float width) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(sourceId);
        buf.writeVarInt(targetId);
        buf.writeVarInt(lifeTicks);
        buf.writeFloat(width);
    }

    public static ZapBoltPayload decode(FriendlyByteBuf buf) {
        return new ZapBoltPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat());
    }
}
