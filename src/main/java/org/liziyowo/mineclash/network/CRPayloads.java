package org.liziyowo.mineclash.network;

import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.client.CameraShakePacket;
import org.liziyowo.mineclash.client.gui.ClashMobEditorScreen;
import org.liziyowo.mineclash.client.renderer.ShockwaveRenderer;
import org.liziyowo.mineclash.client.renderer.ZapBoltRenderer;
import org.liziyowo.mineclash.client.renderer.ZapImpactRenderer;
import org.liziyowo.mineclash.entity.mob.ClashMob;

/**
 * 模组自定义网络包：用于调试工具（调试魔杖）与客户端编辑界面的双向通信。
 */
public final class CRPayloads {
    private CRPayloads() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").executesOn(HandlerThread.MAIN);
        registrar.playToClient(OpenMobEditorPayload.TYPE, OpenMobEditorPayload.STREAM_CODEC, OpenMobEditorPayload::handle);
        registrar.playToClient(CameraShakePacket.TYPE, CameraShakePacket.STREAM_CODEC, CameraShakePacket::handleClient);
        registrar.playToClient(ZapBoltPayload.TYPE, ZapBoltPayload.STREAM_CODEC, ZapBoltPayload::handleClient);
        registrar.playToClient(ZapImpactPayload.TYPE, ZapImpactPayload.STREAM_CODEC, ZapImpactPayload::handleClient);
        registrar.playToClient(ShockwavePayload.TYPE, ShockwavePayload.STREAM_CODEC, ShockwavePayload::handleClient);
        registrar.playToServer(EditClashMobPayload.TYPE, EditClashMobPayload.STREAM_CODEC, EditClashMobPayload::handle);
    }

    /**
     * 服务端 → 客户端：请求为指定 ClashMob 打开编辑界面。
     */
    public record OpenMobEditorPayload(int entityId) implements CustomPacketPayload {
        public static final Type<OpenMobEditorPayload> TYPE = new Type<>(MineClash.prefix("open_mob_editor"));

        public static final StreamCodec<RegistryFriendlyByteBuf, OpenMobEditorPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, OpenMobEditorPayload::entityId,
                        OpenMobEditorPayload::new
                );

        public static void handle(OpenMobEditorPayload payload, IPayloadContext context) {
            if (Minecraft.getInstance().level == null) {
                return;
            }
            Entity entity = Minecraft.getInstance().level.getEntity(payload.entityId());
            if (entity instanceof LivingEntity mob) {
                Minecraft.getInstance().setScreen(new ClashMobEditorScreen(mob));
            }
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * 客户端 → 服务端：将编辑结果应用到目标 ClashMob（Evolved / Heroic / 等级）。
     */
    public record EditClashMobPayload(int entityId, boolean evolved, boolean heroic, int level) implements CustomPacketPayload {
        public static final Type<EditClashMobPayload> TYPE = new Type<>(MineClash.prefix("edit_clash_mob"));

        public static final StreamCodec<RegistryFriendlyByteBuf, EditClashMobPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, EditClashMobPayload::entityId,
                        ByteBufCodecs.BOOL, EditClashMobPayload::evolved,
                        ByteBufCodecs.BOOL, EditClashMobPayload::heroic,
                        ByteBufCodecs.VAR_INT, EditClashMobPayload::level,
                        EditClashMobPayload::new
                );

        public static void handle(EditClashMobPayload payload, IPayloadContext context) {
            Entity entity = context.player().level().getEntity(payload.entityId());
            if (entity instanceof LivingEntity mob) {
                // 等级对所有生物生效；Evolved / Heroic 仍是 ClashMob 专属
                CRLeveled.set(mob, payload.level());
                if (mob instanceof ClashMob clashMob) {
                    clashMob.setEvolved(payload.evolved());
                    clashMob.setHeroic(payload.heroic());
                }
            }
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * 服务端 → 客户端：电击车命中瞬间的电弧视觉（{@link ZapBoltRenderer} 绘制）。
     * 只带实体 id，电弧按 id 实时取双方插值位置来画；命中点的电光另由
     * {@link ZapImpactPayload} 负责。
     *
     * @param sourceId  电弧源（电击车）实体 id
     * @param targetId  电弧目标实体 id
     * @param lifeTicks 电弧存活 tick 数
     * @param width     主干光晕层宽度（格），其余两层与分叉按比例派生
     */
    public record ZapBoltPayload(int sourceId, int targetId, int lifeTicks, float width)
            implements CustomPacketPayload {
        public static final Type<ZapBoltPayload> TYPE = new Type<>(MineClash.prefix("zap_bolt"));

        public static final StreamCodec<RegistryFriendlyByteBuf, ZapBoltPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ZapBoltPayload::sourceId,
                        ByteBufCodecs.VAR_INT, ZapBoltPayload::targetId,
                        ByteBufCodecs.VAR_INT, ZapBoltPayload::lifeTicks,
                        ByteBufCodecs.FLOAT, ZapBoltPayload::width,
                        ZapBoltPayload::new
                );

        public static void handleClient(ZapBoltPayload payload, IPayloadContext context) {
            ZapBoltRenderer.spawn(payload.sourceId(), payload.targetId(), payload.lifeTicks(),
                    payload.width());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * 服务端 → 客户端：电击车命中瞬间的命中特效（{@link ZapImpactRenderer} 绘制）。
     * 独立于电弧，收取时快照目标中心与体积，特效在原地播完，即便目标随后死亡也不中断。
     *
     * @param sourceId  来源实体 id（电击车），用来把命中点从体心修正到电流与目标身体的接触点
     * @param targetId  目标实体 id，用来取命中点与体积（大体型炸得更大）
     * @param sizeScale 整体尺寸缩放（越接近 1 越大）
     * @param lifeTicks 存活 tick 数
     */
    public record ZapImpactPayload(int sourceId, int targetId, float sizeScale, int lifeTicks) implements CustomPacketPayload {
        public static final Type<ZapImpactPayload> TYPE = new Type<>(MineClash.prefix("zap_impact"));

        public static final StreamCodec<RegistryFriendlyByteBuf, ZapImpactPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ZapImpactPayload::sourceId,
                        ByteBufCodecs.VAR_INT, ZapImpactPayload::targetId,
                        ByteBufCodecs.FLOAT, ZapImpactPayload::sizeScale,
                        ByteBufCodecs.VAR_INT, ZapImpactPayload::lifeTicks,
                        ZapImpactPayload::new
                );

        public static void handleClient(ZapImpactPayload payload, IPayloadContext context) {
            ZapImpactRenderer.spawn(payload.sourceId(), payload.targetId(), payload.sizeScale(), payload.lifeTicks());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * 服务端 → 客户端：超级骑士等「砸地」攻击落地的白色冲击波（{@link ShockwaveRenderer}
     * 绘制）。位置与半径在发送时快照，客户端在原地播放一圈扩散、淡出的气浪，不随实体移动。
     *
     * @param x         命中点 x
     * @param y         命中点 y（一般取砸地者脚底高度）
     * @param z         命中点 z
     * @param maxRadius 冲击波扩散到的最大半径（格）
     * @param lifeTicks 冲击波存活 tick 数
     */
    public record ShockwavePayload(float x, float y, float z, float maxRadius, int lifeTicks)
            implements CustomPacketPayload {
        public static final Type<ShockwavePayload> TYPE = new Type<>(MineClash.prefix("shockwave"));

        public static final StreamCodec<RegistryFriendlyByteBuf, ShockwavePayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.FLOAT, ShockwavePayload::x,
                        ByteBufCodecs.FLOAT, ShockwavePayload::y,
                        ByteBufCodecs.FLOAT, ShockwavePayload::z,
                        ByteBufCodecs.FLOAT, ShockwavePayload::maxRadius,
                        ByteBufCodecs.VAR_INT, ShockwavePayload::lifeTicks,
                        ShockwavePayload::new
                );

        public static void handleClient(ShockwavePayload payload, IPayloadContext context) {
            ShockwaveRenderer.spawn(payload.x(), payload.y(), payload.z(),
                    payload.maxRadius(), payload.lifeTicks());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
