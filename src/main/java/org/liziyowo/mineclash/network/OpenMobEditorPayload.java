package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;

/**
 * 服务端 → 客户端：请求为指定生物打开 MineClash 生物调试界面。
 */
public record OpenMobEditorPayload(int entityId) implements CustomPacketPayload {

    public static final Type<OpenMobEditorPayload> TYPE = new Type<>(MineClash.prefix("open_mob_editor"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMobEditorPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, OpenMobEditorPayload::entityId,
                    OpenMobEditorPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
