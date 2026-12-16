package org.liziyowo.mineclash.client;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.client.renderer.HealthBarRenderer;
import org.liziyowo.mineclash.client.renderer.ShockwaveRenderer;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.client.renderer.ZapBoltRenderer;
import org.liziyowo.mineclash.client.renderer.ZapImpactRenderer;

@EventBusSubscriber(modid = MineClash.MODID)
public class CRClientEvents {
    private static float shakeMagnitude = 0.0F;
    private static int shakeDuration = 0;

    /** 晕眩期间视野缩放系数（小于 1，视野变窄 = 镜头拉近）。 */
    private static final float STUN_FOV_SCALE = 0.85F;

    public static void startShake(float magnitude, int duration) {
        // 更强（或同强度但更长）的震动才覆盖当前震动，避免轻微震动打断强烈震动
        if (magnitude > shakeMagnitude || (magnitude == shakeMagnitude && duration > shakeDuration)) {
            shakeMagnitude = magnitude;
            shakeDuration = duration;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.player == null) return;

        if (shakeDuration > 0) {
            shakeDuration--;
        } else if (shakeMagnitude > 0) {
            // 时长耗尽后按比例衰减，直到完全消失
            shakeMagnitude *= 0.75F;
            if (shakeMagnitude < 0.01F) {
                shakeMagnitude = 0.0F;
            }
        }

        spawnFrostParticles(mc);
        ZapBoltRenderer.tick();
        ZapImpactRenderer.tick();
        ShockwaveRenderer.tick();
    }

    /**
     * 晕眩期间把 FOV 修正系数乘上小于 1 的 {@link #STUN_FOV_SCALE}，视野变窄（镜头拉近），
     * 放大「无法掌控身体」的感觉，与缓慢 / 拉弓时的镜头收缩一致。
     */
    @SubscribeEvent
    public static void onComputeFovModifier(ComputeFovModifierEvent event) {
        if (StatusEffectUtils.isStunned(event.getPlayer())) {
            event.setNewFovModifier(event.getNewFovModifier() * STUN_FOV_SCALE);
        }
    }

    /** 给冰冻生物持续撒雪花（纯客户端，仅 32 格内生成以省粒子预算）。 */
    private static void spawnFrostParticles(Minecraft mc) {
        Level level = mc.level;
        if (level == null) {
            return;
        }
        for (Entity entity : ((ClientLevel) level).entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !StatusEffectUtils.isFrozen(living)) {
                continue;
            }
            if (entity.distanceToSqr(mc.player) > 1024.0D) {
                continue;
            }
            if (level.getRandom().nextInt(3) != 0) {
                continue;
            }
            AABB box = living.getBoundingBox();
            double x = box.minX + level.getRandom().nextDouble() * (box.maxX - box.minX);
            double y = box.minY + level.getRandom().nextDouble() * (box.maxY - box.minY);
            double z = box.minZ + level.getRandom().nextDouble() * (box.maxZ - box.minZ);
            level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeMagnitude <= 0.0F) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;

        // 确保是玩家视角
        if (event.getCamera().getEntity() != mc.player) return;

        // 生成随机偏移（强度越大，偏移越大）
        float randomPitch = (float) ((Math.random() - 0.5) * shakeMagnitude * 0.5);
        float randomYaw = (float) ((Math.random() - 0.5) * shakeMagnitude * 0.3);
        float randomRoll = (float) ((Math.random() - 0.5) * shakeMagnitude * 0.2);

        event.setPitch(event.getPitch() + randomPitch);
        event.setYaw(event.getYaw() + randomYaw);
        event.setRoll(event.getRoll() + randomRoll);

    }

    /** 退出登录时释放体积特效的深度目标与缓存。 */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VolumetricVfxRenderer.trim();
    }

    /**
     * 在 {@link RenderLevelStageEvent.Stage#AFTER_TRANSLUCENT_BLOCKS} 阶段统一渲染生物的
     * 头顶血条与护盾条：此时所有实体与半透明方块均已绘制完成，血条最后画，既不会被其他
     * 生物遮挡，也不会被水面染色。
     *
     * <p>等级牌与生命数字不在此绘制（Iris 只在实体渲染主循环内更新原版文字 shader 的 uniforms），
     * 改由 {@code EntityRenderDispatcherMixin} 在实体渲染主循环内绘制。</p>
     */
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        // 体积雾特效在世界渲染完成后绘制（AFTER_LEVEL，深度缓冲完整，遮挡最准）
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            VolumetricVfxRenderer.renderLevel(event);
            return;
        }

        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource bufferSource = mc.renderBuffers().bufferSource();
        Frustum frustum = event.getFrustum();

        // 电击车的闪电视觉：在血条之前写入缓冲，与血条一起于本事件末尾统一 endBatch
        if (mc.level instanceof ClientLevel clientLevel) {
            ZapBoltRenderer.render(clientLevel, camera, poseStack, bufferSource, partialTick);
            ZapImpactRenderer.render(clientLevel, camera, poseStack, bufferSource, partialTick);
            ShockwaveRenderer.render(camera, poseStack, bufferSource, partialTick);
        }

        // 遍历本帧参与渲染的实体，只处理视野内的（frustum 预过滤，减少无效调用）
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!frustum.isVisible(entity.getBoundingBox().inflate(1.0D))) {
                continue;
            }
            // 实体当前位置的插值（与 vanilla 实体渲染保持一致）
            double dx = Mth.lerp(partialTick, entity.xOld, entity.getX()) - camPos.x;
            double dy = Mth.lerp(partialTick, entity.yOld, entity.getY()) - camPos.y;
            double dz = Mth.lerp(partialTick, entity.zOld, entity.getZ()) - camPos.z;
            HealthBarRenderer.hookRender(entity, poseStack, bufferSource, partialTick, dx, dy, dz);
        }

        // 兜底提交血条与护盾条顶点（等级牌顶点在实体阶段随实体缓冲统一 flush）
        if (bufferSource instanceof MultiBufferSource.BufferSource immediate) {
            immediate.endBatch();
        }
    }
}
