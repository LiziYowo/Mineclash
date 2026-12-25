package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;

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
public record ZapImpactPayload(int sourceId, int targetId, float sizeScale, int lifeTicks) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(sourceId);
        buf.writeVarInt(targetId);
        buf.writeFloat(sizeScale);
        buf.writeVarInt(lifeTicks);
    }

    public static ZapImpactPayload decode(FriendlyByteBuf buf) {
        return new ZapImpactPayload(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readVarInt());
    }
}
