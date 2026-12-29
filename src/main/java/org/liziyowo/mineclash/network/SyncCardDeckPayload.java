package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.CardDeckRules;

import java.util.ArrayList;
import java.util.List;

/** 服务端 → 客户端：同步玩家的出战牌组。 */
public record SyncCardDeckPayload(List<ResourceLocation> deck) implements CustomPacketPayload {
    public static final Type<SyncCardDeckPayload> TYPE = new Type<>(MineClash.prefix("sync_card_deck"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCardDeckPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.deck().size());
                payload.deck().forEach(buf::writeResourceLocation);
            },
            buf -> {
                int size = buf.readVarInt();
                if (size < 0 || size > CardDeckRules.MAX_CARD_SLOTS) {
                    throw new IllegalArgumentException("Invalid Clash card deck size: " + size);
                }
                List<ResourceLocation> deck = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    deck.add(buf.readResourceLocation());
                }
                return new SyncCardDeckPayload(List.copyOf(deck));
            }
    );

    public SyncCardDeckPayload {
        deck = List.copyOf(deck);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
