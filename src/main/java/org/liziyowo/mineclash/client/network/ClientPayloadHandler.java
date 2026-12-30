package org.liziyowo.mineclash.client.network;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.client.CRClientEvents;
import org.liziyowo.mineclash.client.gui.ClashMobEditorScreen;
import org.liziyowo.mineclash.client.renderer.ShockwaveRenderer;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.client.renderer.ZapBoltRenderer;
import org.liziyowo.mineclash.client.renderer.ZapImpactRenderer;
import org.liziyowo.mineclash.card.CardDefinitions;
import org.liziyowo.mineclash.client.card.ClientCardState;
import org.liziyowo.mineclash.network.CameraShakePayload;
import org.liziyowo.mineclash.network.MagicBallExplosionPayload;
import org.liziyowo.mineclash.network.OpenMobEditorPayload;
import org.liziyowo.mineclash.network.ShockwavePayload;
import org.liziyowo.mineclash.network.SyncClashMobDefinitionsPayload;
import org.liziyowo.mineclash.network.SyncCardDefinitionsPayload;
import org.liziyowo.mineclash.network.SyncCardDeckPayload;
import org.liziyowo.mineclash.network.SyncCardCollectionPayload;
import org.liziyowo.mineclash.network.SyncCardCooldownsPayload;
import org.liziyowo.mineclash.network.SyncEvolutionCyclesPayload;
import org.liziyowo.mineclash.network.SyncElixirPayload;
import org.liziyowo.mineclash.network.ZapBoltPayload;
import org.liziyowo.mineclash.network.ZapImpactPayload;
import org.liziyowo.mineclash.unit.ClashMobDefinitions;

/**
 * 客户端专用：处理服务端发来的网络包（打开界面、相机震动、视觉特效）。
 */
public final class ClientPayloadHandler {

    private ClientPayloadHandler() {
    }

    public static void handleOpenMobEditor(OpenMobEditorPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Entity entity = minecraft.level.getEntity(payload.entityId());
        if (entity instanceof LivingEntity mob) {
            minecraft.setScreen(new ClashMobEditorScreen(mob));
        }
    }

    public static void handleCameraShake(CameraShakePayload payload) {
        CRClientEvents.startShake(payload.strength(), payload.duration());
    }

    public static void handleZapBolt(ZapBoltPayload payload) {
        ZapBoltRenderer.spawn(payload.sourceId(), payload.targetId(), payload.lifeTicks(), payload.width());
    }

    public static void handleZapImpact(ZapImpactPayload payload) {
        ZapImpactRenderer.spawn(payload.sourceId(), payload.targetId(), payload.sizeScale(), payload.lifeTicks());
    }

    public static void handleShockwave(ShockwavePayload payload) {
        ShockwaveRenderer.spawn(payload.x(), payload.y(), payload.z(), payload.maxRadius(), payload.lifeTicks());
    }

    public static void handleMagicBallExplosion(MagicBallExplosionPayload payload) {
        float scale = payload.evolved() ? 1.25F : 1.0F;
        VolumetricVfxRenderer.spawnExplosion(new Vec3(payload.x(), payload.y(), payload.z()),
                payload.radius(), VolumetricVfxRenderer.VfxPalette.evolved(payload.evolved()), scale);
    }

    public static void handleSyncClashMobDefinitions(SyncClashMobDefinitionsPayload payload) {
        ClashMobDefinitions.applySync(payload.definitions());
    }

    public static void handleSyncCardDefinitions(SyncCardDefinitionsPayload payload) {
        CardDefinitions.applySync(payload.cards(), payload.rarities());
        org.liziyowo.mineclash.client.card.CardFrameGeometry.clearCache();
    }

    public static void handleSyncCardDeck(SyncCardDeckPayload payload) {
        ClientCardState.setDeck(payload.deck());
    }

    public static void handleSyncElixir(SyncElixirPayload payload) {
        ClientCardState.setElixir(payload.elixir());
    }

    public static void handleSyncCardCooldowns(SyncCardCooldownsPayload payload) {
        ClientCardState.setCooldowns(payload.cooldowns());
    }

    public static void handleSyncEvolutionCycles(SyncEvolutionCyclesPayload payload) {
        ClientCardState.setEvolutionCycles(payload.cycles());
    }

    public static void handleHandState(org.liziyowo.mineclash.network.SyncHandStatePayload payload) {
        ClientCardState.acknowledge(payload);
    }

    public static void handleSyncCardCollection(SyncCardCollectionPayload payload) {
        ClientCardState.setUnlocked(payload.unlocked());
    }

}
