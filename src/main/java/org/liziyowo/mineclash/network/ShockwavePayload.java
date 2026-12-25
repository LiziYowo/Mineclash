package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;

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
public record ShockwavePayload(float x, float y, float z, float maxRadius, int lifeTicks) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(x);
        buf.writeFloat(y);
        buf.writeFloat(z);
        buf.writeFloat(maxRadius);
        buf.writeVarInt(lifeTicks);
    }

    public static ShockwavePayload decode(FriendlyByteBuf buf) {
        return new ShockwavePayload(buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readVarInt());
    }
}
