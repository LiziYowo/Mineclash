package org.liziyowo.mineclash.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.liziyowo.mineclash.client.network.ClientPayloadHandler;

/**
 * 模组网络包注册。
 *
 * <p>网络包的数据结构与编解码统一放在 {@code network} 包中；客户端处理逻辑位于
 * {@link ClientPayloadHandler}，服务端处理逻辑位于 {@link ServerPayloadHandler}。</p>
 */
public final class CRPayloads {

    private CRPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        // 13：移除卡牌 summon_effect，部署组支持 sound / end_sound。
        PayloadRegistrar registrar = event.registrar("13").executesOn(HandlerThread.MAIN);

        registrar.playToClient(OpenMobEditorPayload.TYPE, OpenMobEditorPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleOpenMobEditor(payload));
        registrar.playToClient(CameraShakePayload.TYPE, CameraShakePayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleCameraShake(payload));
        registrar.playToClient(ZapBoltPayload.TYPE, ZapBoltPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleZapBolt(payload));
        registrar.playToClient(ZapImpactPayload.TYPE, ZapImpactPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleZapImpact(payload));
        registrar.playToClient(ShockwavePayload.TYPE, ShockwavePayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleShockwave(payload));
        registrar.playToClient(MagicBallExplosionPayload.TYPE, MagicBallExplosionPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleMagicBallExplosion(payload));
        registrar.playToClient(SyncClashMobDefinitionsPayload.TYPE, SyncClashMobDefinitionsPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncClashMobDefinitions(payload));
        registrar.playToClient(SyncCardDefinitionsPayload.TYPE, SyncCardDefinitionsPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncCardDefinitions(payload));
        registrar.playToClient(SyncCardDeckPayload.TYPE, SyncCardDeckPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncCardDeck(payload));
        registrar.playToClient(SyncElixirPayload.TYPE, SyncElixirPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncElixir(payload));
        registrar.playToClient(SyncCardCooldownsPayload.TYPE, SyncCardCooldownsPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncCardCooldowns(payload));
        registrar.playToClient(SyncEvolutionCyclesPayload.TYPE, SyncEvolutionCyclesPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncEvolutionCycles(payload));
        registrar.playToClient(SyncCardCollectionPayload.TYPE, SyncCardCollectionPayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleSyncCardCollection(payload));
        registrar.optional().playToClient(SyncHandStatePayload.TYPE, SyncHandStatePayload.STREAM_CODEC,
                (payload, context) -> ClientPayloadHandler.handleHandState(payload));
        registrar.playToServer(EditClashMobPayload.TYPE, EditClashMobPayload.STREAM_CODEC,
                ServerPayloadHandler::handleEditClashMob);
        registrar.playToServer(CastCardPayload.TYPE, CastCardPayload.STREAM_CODEC,
                ServerPayloadHandler::handleCastCard);
        registrar.playToServer(SetCardDeckPayload.TYPE, SetCardDeckPayload.STREAM_CODEC,
                ServerPayloadHandler::handleSetCardDeck);
    }
}
