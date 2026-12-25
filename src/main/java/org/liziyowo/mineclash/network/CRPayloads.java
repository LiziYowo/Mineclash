package org.liziyowo.mineclash.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.client.network.ClientPayloadHandler;

/**
 * 模组网络包注册与发送入口。
 *
 * <p>网络包的数据结构与编解码统一放在 {@code network} 包中；客户端处理逻辑位于
 * {@link ClientPayloadHandler}，服务端处理逻辑位于 {@link ServerPayloadHandler}。</p>
 */
public final class CRPayloads {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            MineClash.prefix("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static boolean registered;

    private CRPayloads() {
    }

    /**
     * 在模组构造阶段调用。SimpleChannel 注册完成后才能发送消息。
     */
    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        int id = 0;
        CHANNEL.registerMessage(id++, OpenMobEditorPayload.class,
                OpenMobEditorPayload::encode, OpenMobEditorPayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleOpenMobEditor(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id++, CameraShakePayload.class,
                CameraShakePayload::encode, CameraShakePayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleCameraShake(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id++, ZapBoltPayload.class,
                ZapBoltPayload::encode, ZapBoltPayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleZapBolt(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id++, ZapImpactPayload.class,
                ZapImpactPayload::encode, ZapImpactPayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleZapImpact(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id++, ShockwavePayload.class,
                ShockwavePayload::encode, ShockwavePayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleShockwave(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id++, MagicBallExplosionPayload.class,
                MagicBallExplosionPayload::encode, MagicBallExplosionPayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleMagicBallExplosion(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id++, SyncClashMobDefinitionsPayload.class,
                SyncClashMobDefinitionsPayload::encode, SyncClashMobDefinitionsPayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPayloadHandler.handleSyncClashMobDefinitions(payload)));
                    context.setPacketHandled(true);
                });

        CHANNEL.registerMessage(id, EditClashMobPayload.class,
                EditClashMobPayload::encode, EditClashMobPayload::decode,
                (payload, supplier) -> {
                    NetworkEvent.Context context = supplier.get();
                    ServerPlayer sender = context.getSender();
                    context.enqueueWork(() -> {
                        if (sender != null) {
                            ServerPayloadHandler.handleEditClashMob(sender, payload);
                        }
                    });
                    context.setPacketHandled(true);
                });
    }

    public static <MSG> void sendToPlayer(ServerPlayer player, MSG message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToAllPlayers(MSG message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayersTrackingEntityAndSelf(Entity entity, MSG message) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }
}
