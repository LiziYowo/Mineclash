package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.CardDefinition;
import org.liziyowo.mineclash.card.CardRarityDefinition;

import java.util.HashMap;
import java.util.Map;

/**
 * 服务端 → 客户端：同步卡牌定义与卡牌稀有度定义表。
 */
public record SyncCardDefinitionsPayload(
        Map<ResourceLocation, CardDefinition> cards,
        Map<ResourceLocation, CardRarityDefinition> rarities
) implements CustomPacketPayload {

    private static final int MAX_ENTRIES = 4096;

    public static final Type<SyncCardDefinitionsPayload> TYPE =
            new Type<>(MineClash.prefix("sync_card_definitions"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCardDefinitionsPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.cards().size());
                        payload.cards().forEach((id, definition) -> {
                            buf.writeResourceLocation(id);
                            definition.encode(buf);
                        });
                        buf.writeVarInt(payload.rarities().size());
                        payload.rarities().forEach((id, definition) -> {
                            buf.writeResourceLocation(id);
                            definition.encode(buf);
                        });
                    },
                    buf -> {
                        Map<ResourceLocation, CardDefinition> cards = new HashMap<>();
                        int cardCount = buf.readVarInt();
                        if (cardCount < 0 || cardCount > MAX_ENTRIES) {
                            throw new IllegalArgumentException("Invalid Clash card count: " + cardCount);
                        }
                        for (int i = 0; i < cardCount; i++) {
                            cards.put(buf.readResourceLocation(), CardDefinition.decode(buf));
                        }
                        Map<ResourceLocation, CardRarityDefinition> rarities = new HashMap<>();
                        int rarityCount = buf.readVarInt();
                        if (rarityCount < 0 || rarityCount > MAX_ENTRIES) {
                            throw new IllegalArgumentException("Invalid Clash rarity count: " + rarityCount);
                        }
                        for (int i = 0; i < rarityCount; i++) {
                            rarities.put(buf.readResourceLocation(), CardRarityDefinition.decode(buf));
                        }
                        return new SyncCardDefinitionsPayload(Map.copyOf(cards), Map.copyOf(rarities));
                    }
            );

    public SyncCardDefinitionsPayload {
        cards = Map.copyOf(cards);
        rarities = Map.copyOf(rarities);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
