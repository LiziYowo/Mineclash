package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;

import java.util.HashMap;
import java.util.Map;

/** 服务端 → 客户端：同步当前所有卡牌的冷却剩余 tick。 */
public record SyncCardCooldownsPayload(Map<ResourceLocation, Integer> cooldowns)
        implements CustomPacketPayload {
    public static final Type<SyncCardCooldownsPayload> TYPE =
            new Type<>(MineClash.prefix("sync_card_cooldowns"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCardCooldownsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.cooldowns().size());
                payload.cooldowns().forEach((cardId, ticks) -> {
                    buf.writeResourceLocation(cardId);
                    buf.writeVarInt(ticks);
                });
            },
            buf -> {
                int size = buf.readVarInt();
                if (size < 0 || size > 4096) {
                    throw new IllegalArgumentException("Invalid Clash card cooldown count: " + size);
                }
                Map<ResourceLocation, Integer> cooldowns = new HashMap<>();
                for (int i = 0; i < size; i++) {
                    ResourceLocation cardId = buf.readResourceLocation();
                    int ticks = buf.readVarInt();
                    if (ticks < 0) {
                        throw new IllegalArgumentException("Invalid Clash card cooldown ticks: " + ticks);
                    }
                    if (ticks > 0) cooldowns.put(cardId, ticks);
                }
                return new SyncCardCooldownsPayload(Map.copyOf(cooldowns));
            }
    );

    public SyncCardCooldownsPayload {
        cooldowns = Map.copyOf(cooldowns);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
