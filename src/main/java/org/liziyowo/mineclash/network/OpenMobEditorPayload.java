package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * 服务端 → 客户端：请求为指定生物打开 MineClash 生物调试界面。
 */
public record OpenMobEditorPayload(int entityId) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
    }

    public static OpenMobEditorPayload decode(FriendlyByteBuf buf) {
        return new OpenMobEditorPayload(buf.readVarInt());
    }
}
