package org.liziyowo.mineclash.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.liziyowo.mineclash.MineClash;

/**
 * 服务端 → 客户端：请求客户端触发一次相机震动（镜头随机抖动）。
 *
 * <p>震动状态由 {@link CRClientEvents#startShake} 统一维护，新震动需强度更大（或同强度但
 * 更长）才覆盖当前震动，避免被轻微震动打断。用法：{@code sendToPlayer(player, 0.6F, 40)}
 * 或 {@code sendToAll(0.8F, 60)}。</p>
 */
public record CameraShakePacket(float strength, int duration) implements CustomPacketPayload {

    public static final Type<CameraShakePacket> TYPE = new Type<>(MineClash.prefix("camera_shake"));

    public static final StreamCodec<FriendlyByteBuf, CameraShakePacket> STREAM_CODEC =
            StreamCodec.ofMember(
                    (packet, buf) -> {
                        buf.writeFloat(packet.strength());
                        buf.writeInt(packet.duration());
                    },
                    buf -> new CameraShakePacket(buf.readFloat(), buf.readInt())
            );

    /** 发送给单个玩家；strength ≤ 0 或 duration ≤ 0 时忽略。 */
    public static void sendToPlayer(ServerPlayer player, float strength, int duration) {
        if (strength <= 0.0F || duration <= 0) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new CameraShakePacket(strength, duration));
    }

    /** 发送给所有在线玩家；strength ≤ 0 或 duration ≤ 0 时忽略。 */
    public static void sendToAll(float strength, int duration) {
        if (strength <= 0.0F || duration <= 0) {
            return;
        }
        PacketDistributor.sendToAllPlayers(new CameraShakePacket(strength, duration));
    }

    public static void handleClient(final CameraShakePacket packet, final IPayloadContext context) {
        CRClientEvents.startShake(packet.strength(), packet.duration());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
