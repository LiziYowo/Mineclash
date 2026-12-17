package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.unit.ClashMobDefinition;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务端 → 客户端：同步 ClashMob 数值定义表。
 */
public record SyncClashMobDefinitionsPayload(Map<ResourceLocation, ClashMobDefinition> definitions)
        implements CustomPacketPayload {

    public static final Type<SyncClashMobDefinitionsPayload> TYPE =
            new Type<>(MineClash.prefix("sync_clash_mob_definitions"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncClashMobDefinitionsPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.definitions().size());
                        payload.definitions().forEach((id, definition) -> {
                            buf.writeResourceLocation(id);
                            definition.encode(buf);
                        });
                    },
                    buf -> {
                        int size = buf.readVarInt();
                        if (size < 0 || size > 4096) {
                            throw new IllegalArgumentException("Invalid ClashMob definition count: " + size);
                        }
                        Map<ResourceLocation, ClashMobDefinition> definitions = new HashMap<>();
                        for (int i = 0; i < size; i++) {
                            ResourceLocation id = buf.readResourceLocation();
                            definitions.put(id, ClashMobDefinition.decode(buf));
                        }
                        return new SyncClashMobDefinitionsPayload(Map.copyOf(definitions));
                    }
            );

    public SyncClashMobDefinitionsPayload {
        definitions = Map.copyOf(definitions);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
