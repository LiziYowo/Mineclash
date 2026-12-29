package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;

import java.util.HashSet;
import java.util.Set;

/** 服务端 → 客户端：同步玩家已解锁的卡牌集合。 */
public record SyncCardCollectionPayload(Set<ResourceLocation> unlocked) implements CustomPacketPayload {
    private static final int MAX_CARDS = 4096;

    public static final Type<SyncCardCollectionPayload> TYPE =
            new Type<>(MineClash.prefix("sync_card_collection"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCardCollectionPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.unlocked().size());
                        payload.unlocked().forEach(buf::writeResourceLocation);
                    },
                    buf -> {
                        int size = buf.readVarInt();
                        if (size < 0 || size > MAX_CARDS) {
                            throw new IllegalArgumentException("Invalid Clash card collection size: " + size);
                        }
                        Set<ResourceLocation> unlocked = new HashSet<>(size);
                        for (int i = 0; i < size; i++) {
                            unlocked.add(buf.readResourceLocation());
                        }
                        return new SyncCardCollectionPayload(Set.copyOf(unlocked));
                    }
            );

    public SyncCardCollectionPayload {
        unlocked = Set.copyOf(unlocked);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
