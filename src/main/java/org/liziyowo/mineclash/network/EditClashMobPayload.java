package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.liziyowo.mineclash.MineClash;

/**
 * 客户端 → 服务端：把调试界面中的等级、觉醒、勇者设置应用到目标生物。
 */
public record EditClashMobPayload(int entityId, boolean evolved, boolean heroic, int level) implements CustomPacketPayload {

    public static final Type<EditClashMobPayload> TYPE = new Type<>(MineClash.prefix("edit_clash_mob"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EditClashMobPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, EditClashMobPayload::entityId,
                    ByteBufCodecs.BOOL, EditClashMobPayload::evolved,
                    ByteBufCodecs.BOOL, EditClashMobPayload::heroic,
                    ByteBufCodecs.VAR_INT, EditClashMobPayload::level,
                    EditClashMobPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
