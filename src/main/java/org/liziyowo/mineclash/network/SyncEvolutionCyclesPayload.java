package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.CardEvolution;

import java.util.HashMap;
import java.util.Map;

/** 服务端 → 客户端：同步每张卡当前已经积累的觉醒循环次数。 */
public record SyncEvolutionCyclesPayload(Map<ResourceLocation, Integer> cycles)
        implements CustomPacketPayload {
    public static final Type<SyncEvolutionCyclesPayload> TYPE =
            new Type<>(MineClash.prefix("sync_evolution_cycles"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncEvolutionCyclesPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.cycles().size());
                        payload.cycles().forEach((cardId, count) -> {
                            buf.writeResourceLocation(cardId);
                            buf.writeVarInt(count);
                        });
                    },
                    buf -> {
                        int size = buf.readVarInt();
                        if (size < 0 || size > 4096) {
                            throw new IllegalArgumentException("Invalid Clash evolution cycle count: " + size);
                        }
                        Map<ResourceLocation, Integer> cycles = new HashMap<>();
                        for (int i = 0; i < size; i++) {
                            ResourceLocation cardId = buf.readResourceLocation();
                            int count = buf.readVarInt();
                            if (count < 0 || count > CardEvolution.MAX_CYCLES) {
                                throw new IllegalArgumentException("Invalid Clash evolution cycle: " + count);
                            }
                            if (count > 0) cycles.put(cardId, count);
                        }
                        return new SyncEvolutionCyclesPayload(Map.copyOf(cycles));
                    }
            );

    public SyncEvolutionCyclesPayload {
        cycles = Map.copyOf(cycles);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
