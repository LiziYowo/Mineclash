package org.liziyowo.mineclash.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.card.CardCasting;
import org.liziyowo.mineclash.card.CardCollection;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Optional companion to the original v12 packets. One snapshot on collection changes;
 * one short acknowledgement on cast. No per-tick scans or repeated catalog transfers.
 */
public record SyncHandStatePayload(Optional<ResourceLocation> last, Optional<ResourceLocation> used,
                                   boolean accepted, Map<ResourceLocation,Integer> levels) implements CustomPacketPayload {
    public static final Type<SyncHandStatePayload> TYPE = new Type<>(MineClash.prefix("hand_state_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,SyncHandStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf,p) -> {
                buf.writeOptional(p.last, (b,id) -> b.writeResourceLocation(id));
                buf.writeOptional(p.used, (b,id) -> b.writeResourceLocation(id));
                buf.writeBoolean(p.accepted);
                buf.writeVarInt(p.levels.size());
                p.levels.forEach((id,value) -> {
                    buf.writeResourceLocation(id);
                    buf.writeVarInt(value);
                });
            },
            buf -> {
                var last=buf.readOptional(b -> b.readResourceLocation());
                var used=buf.readOptional(b -> b.readResourceLocation());
                boolean ok=buf.readBoolean();
                int size=buf.readVarInt();
                if (size<0 || size>4096 || used.isPresent() && size!=0)
                    throw new IllegalArgumentException("Invalid hand update");
                Map<ResourceLocation,Integer> levels=new HashMap<>();
                for (int i=0;i<size;i++) levels.put(buf.readResourceLocation(), Math.clamp(buf.readVarInt(),1,255));
                return new SyncHandStatePayload(last,used,ok,Map.copyOf(levels));
            }
    );

    @Override public Type<SyncHandStatePayload> type() { return TYPE; }

    public static void refresh(ServerPlayer player) {
        if (player.connection==null || !player.connection.hasChannel(TYPE)) return;
        Map<ResourceLocation,Integer> levels=new HashMap<>();
        for (var id:CardCollection.unlockedCards(player)) levels.put(id,CardCollection.level(player,id));
        PacketDistributor.sendToPlayer(player,new SyncHandStatePayload(CardCasting.previous(player),
                Optional.empty(),true,Map.copyOf(levels)));
    }

    static void result(ServerPlayer player, ResourceLocation requested, boolean accepted) {
        if (player.connection!=null && player.connection.hasChannel(TYPE))
            PacketDistributor.sendToPlayer(player,new SyncHandStatePayload(CardCasting.previous(player),
                    Optional.of(requested),accepted,Map.of()));
    }
}
