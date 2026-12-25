package org.liziyowo.mineclash.client;

import net.minecraftforge.fml.common.Mod;
import org.liziyowo.mineclash.util.StatusEffectUtils;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import org.joml.Quaternionf;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.client.renderer.HealthBarRenderer;
import org.liziyowo.mineclash.client.renderer.ShockwaveRenderer;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.client.renderer.ZapBoltRenderer;
import org.liziyowo.mineclash.client.renderer.ZapImpactRenderer;

@Mod.EventBusSubscriber(modid = MineClash.MODID)
public class CRClientEvents {
    private static float shakeMagnitude = 0.0F;
    private static int shakeDuration = 0;
    /** 当前帧 GameRenderer 实际使用的相机 roll，供 HUD 重建世界视图矩阵。 */
    private static float lastCameraRoll = 0.0F;
    /** 头顶 HUD 专用缓冲：按图层 flush，避免污染/依赖主缓冲中其它阶段的顶点顺序。 */
    private static final MultiBufferSource.BufferSource HUD_BUFFER =
            MultiBufferSource.immediate(new BufferBuilder(131072));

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
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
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

    /** 在所有相机角度修改完成后记录最终 roll，HUD 视图矩阵需要与 GameRenderer 保持一致。 */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void captureCameraRoll(ViewportEvent.ComputeCameraAngles event) {
        lastCameraRoll = event.getRoll();
    }

    /** 退出登录时释放体积特效的深度目标与缓存。 */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VolumetricVfxRenderer.trim();
    }

    /**
     * 头顶 HUD 默认在 {@link RenderLevelStageEvent.Stage#AFTER_LEVEL} 阶段绘制，此时世界渲染
     * （含水、云、天气）已全部完成。各元素使用独立贴图，渲染器按图层顺序逐层绘制并 flush；
     * 数字使用原版 MC 字体字形配合自定义着色器，不再依赖实体渲染阶段。
     */
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        // 世界渲染完成后：先画体积雾特效，再画头顶 HUD
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            VolumetricVfxRenderer.renderLevel(event);
            renderHealthBars(event);
            return;
        }

        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Camera camera = event.getCamera();
        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource bufferSource = mc.renderBuffers().bufferSource();

        // 电击车的闪电视觉
        ClientLevel clientLevel = mc.level;
        ZapBoltRenderer.render(clientLevel, camera, poseStack, bufferSource, partialTick);
        ZapImpactRenderer.render(clientLevel, camera, poseStack, bufferSource, partialTick);
        ShockwaveRenderer.render(camera, poseStack, bufferSource, partialTick);

        // 兜底提交电击视觉顶点
        if (bufferSource instanceof MultiBufferSource.BufferSource immediate) {
            immediate.endBatch();
        }
    }

    private static void renderHealthBars(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        float partialTick = event.getPartialTick();

        // 1.20.1 的 AFTER_LEVEL 事件把投影矩阵栈放在 getPoseStack() 里，不能当作世界视图矩阵；
        // Camera.rotation() 的角度约定也与 1.21.1 不同，不能直接照搬 conjugate。
        // 按 GameRenderer.renderLevel 的顺序从相机角度重建世界视图，并把投影设为事件给出的投影矩阵。
        PoseStack viewStack = new PoseStack();
        viewStack.mulPose(Axis.ZP.rotationDegrees(lastCameraRoll));
        viewStack.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
        viewStack.mulPose(Axis.YP.rotationDegrees(camera.getYRot() + 180.0F));
        Quaternionf viewRotation = viewStack.last().pose().getNormalizedRotation(new Quaternionf());
        Quaternionf billboardOrientation = viewRotation.conjugate(new Quaternionf());
        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.setIdentity();
        modelViewStack.mulPose(viewRotation);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.applyModelViewMatrix();
        try {
            HealthBarRenderer.renderAll(mc.level, event.getFrustum(), camPos, partialTick, HUD_BUFFER, billboardOrientation);
            HUD_BUFFER.endBatch();
        } finally {
            RenderSystem.restoreProjectionMatrix();
            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }
}
