package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * 服务端 → 客户端：女巫魔法球在真实命中点爆炸的特效。
 *
 * <p>位置在服务端命中检测时确定，避免客户端用旧位置播放爆炸特效造成“在目标前方提前爆炸”。</p>
 */
public record MagicBallExplosionPayload(float x, float y, float z, float radius, boolean evolved) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(x);
        buf.writeFloat(y);
        buf.writeFloat(z);
        buf.writeFloat(radius);
        buf.writeBoolean(evolved);
    }

    public static MagicBallExplosionPayload decode(FriendlyByteBuf buf) {
        return new MagicBallExplosionPayload(buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readBoolean());
    }
}
