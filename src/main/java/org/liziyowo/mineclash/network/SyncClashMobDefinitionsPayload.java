package org.liziyowo.mineclash.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.unit.ClashMobDefinition;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务端 → 客户端：同步 ClashMob 数值定义表。
 */
public record SyncClashMobDefinitionsPayload(Map<ResourceLocation, ClashMobDefinition> definitions) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(definitions.size());
        definitions.forEach((id, definition) -> {
            buf.writeResourceLocation(id);
            definition.encode(buf);
        });
    }

    public static SyncClashMobDefinitionsPayload decode(FriendlyByteBuf buf) {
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

    public SyncClashMobDefinitionsPayload {
        definitions = Map.copyOf(definitions);
    }

}
