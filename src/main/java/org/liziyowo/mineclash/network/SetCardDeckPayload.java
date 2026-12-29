package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.CardDeckRules;

import java.util.ArrayList;
import java.util.List;

/** 客户端 → 服务端：提交一份完整的出战牌组，由服务端校验后保存并回传权威牌组。 */
public record SetCardDeckPayload(List<ResourceLocation> deck) implements CustomPacketPayload {
    public static final Type<SetCardDeckPayload> TYPE = new Type<>(MineClash.prefix("set_card_deck"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetCardDeckPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.deck().size());
                payload.deck().forEach(buf::writeResourceLocation);
            },
            buf -> {
                int size = buf.readVarInt();
                if (size < 0 || size > CardDeckRules.MAX_CARD_SLOTS) {
                    throw new IllegalArgumentException("Invalid Clash card deck update size: " + size);
                }
                List<ResourceLocation> deck = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    deck.add(buf.readResourceLocation());
                }
                return new SetCardDeckPayload(List.copyOf(deck));
            }
    );

    public SetCardDeckPayload {
        deck = List.copyOf(deck);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
