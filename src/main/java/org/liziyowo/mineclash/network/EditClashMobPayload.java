package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * 客户端 → 服务端：把调试界面中的等级、觉醒、勇者设置应用到目标生物。
 */
public record EditClashMobPayload(int entityId, boolean evolved, boolean heroic, int level) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBoolean(evolved);
        buf.writeBoolean(heroic);
        buf.writeVarInt(level);
    }

    public static EditClashMobPayload decode(FriendlyByteBuf buf) {
        return new EditClashMobPayload(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt());
    }
}
