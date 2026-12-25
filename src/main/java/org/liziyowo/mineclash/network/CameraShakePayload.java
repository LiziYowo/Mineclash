package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * 服务端 → 客户端：请求客户端触发一次相机震动（镜头随机抖动）。
 *
 * <p>震动状态由客户端统一维护，新震动需强度更大（或同强度但更长）才覆盖当前震动，
 * 避免被轻微震动打断。用法：{@code sendToPlayer(player, 0.6F, 40)}
 * 或 {@code sendToAll(0.8F, 60)}。</p>
 */
public record CameraShakePayload(float strength, int duration) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(strength);
        buf.writeInt(duration);
    }

    public static CameraShakePayload decode(FriendlyByteBuf buf) {
        return new CameraShakePayload(buf.readFloat(), buf.readInt());
    }

    /** 发送给单个玩家；strength ≤ 0 或 duration ≤ 0 时忽略。 */
    public static void sendToPlayer(ServerPlayer player, float strength, int duration) {
        if (strength <= 0.0F || duration <= 0) {
            return;
        }
        CRPayloads.sendToPlayer(player, new CameraShakePayload(strength, duration));
    }

    /** 发送给所有在线玩家；strength ≤ 0 或 duration ≤ 0 时忽略。 */
    public static void sendToAll(float strength, int duration) {
        if (strength <= 0.0F || duration <= 0) {
            return;
        }
        CRPayloads.sendToAllPlayers(new CameraShakePayload(strength, duration));
    }
}
