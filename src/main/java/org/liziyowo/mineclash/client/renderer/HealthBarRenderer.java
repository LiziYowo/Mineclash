package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayerRegistry;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyleSelector;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * 生物头顶 HUD 渲染入口。
 *
 * <p>血条和护盾条在 {@code AFTER_LEVEL} 阶段绘制，晚于水、云和天气；等级牌与生命数字默认也在
 * 该阶段绘制，但检测到 Iris/Oculus 时会回退到实体渲染阶段以兼容原版文字 shader。
 * 由于资源使用独立贴图，不能再依赖同一 RenderType 的顶点顺序：这里先收集可见实体上下文，
 * 再按图层顺序逐层渲染，并在每层结束后强制 flush，从而保证叠放顺序确定。</p>
 *
 * <p>等级牌和数字使用原版 MC 字体；底图/装饰层/文字层同样按注册顺序分批绘制。</p>
 */
public class HealthBarRenderer {
    private static final double RENDER_DISTANCE = 32.0D;
    /**
     * Iris/Oculus 只在实体渲染主循环更新原版文字 shader 的 uniforms。检测到光影模组时，
     * 等级牌（含底图、装饰和数字）回退到实体阶段绘制；普通环境全部在 AFTER_LEVEL 绘制。
     */
    private static final boolean USE_ENTITY_STAGE_BADGES =
            ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");

    public static void renderAll(
            ClientLevel level,
            Frustum frustum,
            Vec3 cameraPos,
            float partialTick,
            MultiBufferSource.BufferSource buffer
    ) {
        if (!CRConfig.ENABLE_HEALTH_DISPLAY.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player localPlayer = minecraft.player;
        if (localPlayer == null) {
            return;
        }

        Quaternionf cameraOrientation = minecraft.getEntityRenderDispatcher().cameraOrientation();
        List<HealthBarContext> contexts = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (frustum != null && !frustum.isVisible(entity.getBoundingBox().inflate(1.0D))) {
                continue;
            }
            if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive()) {
                continue;
            }
            if (livingEntity instanceof Player player && player.isLocalPlayer()) {
                continue;
            }
            if (localPlayer.distanceToSqr(livingEntity) > RENDER_DISTANCE * RENDER_DISTANCE) {
                continue;
            }
            if (livingEntity.isInvisibleTo(localPlayer)) {
                continue;
            }
            if (livingEntity.getMaxHealth() <= 0.0F) {
                continue;
            }

            HealthBarStyle style = HealthBarStyleSelector.barStyle(livingEntity);
            ShieldBarStyle shieldStyle = HealthBarStyleSelector.shieldStyle(livingEntity);
            HealthBarBadgeStyle badgeStyle = HealthBarStyleSelector.badgeStyle(livingEntity);
            HealthBarLayout layout = HealthBarLayout.create(livingEntity, style, shieldStyle, badgeStyle);

            double x = Mth.lerp(partialTick, entity.xOld, entity.getX()) - cameraPos.x;
            double y = Mth.lerp(partialTick, entity.yOld, entity.getY()) - cameraPos.y;
            double z = Mth.lerp(partialTick, entity.zOld, entity.getZ()) - cameraPos.z;
            PoseStack poseStack = new PoseStack();
            layout.applyWorldTransform(poseStack, x, y, z, cameraOrientation);
            contexts.add(new HealthBarContext(
                    livingEntity, layout, style, shieldStyle, badgeStyle, poseStack, buffer, partialTick));
        }

        boolean drawBars = CRConfig.ENABLE_HEALTH_BAR.get();
        for (HealthBarLayer layer : HealthBarLayerRegistry.barLayers()) {
            if (drawBars) {
                for (HealthBarContext context : contexts) {
                    if (context.layout().showBars()) {
                        layer.render(context);
                    }
                }
            }
            buffer.endBatch();
        }

        if (!USE_ENTITY_STAGE_BADGES) {
            for (HealthBarLayer layer : HealthBarLayerRegistry.badgeLayers()) {
                for (HealthBarContext context : contexts) {
                    // 盔甲架不是战斗单位，不参与等级牌与生命数字
                    if (!(context.entity() instanceof ArmorStand)) {
                        layer.render(context);
                    }
                }
                buffer.endBatch();
            }
        }
    }

    /**
     * 仅 Iris/Oculus 环境使用：在实体渲染主循环内绘制等级牌与生命数字。
     *
     * <p>调用方是 {@code EntityRenderDispatcherMixin}，此时原版文字 shader 的 uniforms 已更新。
     * 每个等级牌图层绘制后立即 flush，保证底图、装饰层和文字层顺序确定。</p>
     */
    public static void renderEntityStageBadges(
            Entity entity,
            PoseStack poseStack,
            MultiBufferSource.BufferSource buffer,
            float partialTick
    ) {
        if (!USE_ENTITY_STAGE_BADGES || !CRConfig.ENABLE_HEALTH_DISPLAY.get()) {
            return;
        }
        if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive()) {
            return;
        }
        if (livingEntity instanceof Player player && player.isLocalPlayer()) {
            return;
        }
        if (livingEntity instanceof ArmorStand) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || minecraft.player.distanceToSqr(livingEntity) > RENDER_DISTANCE * RENDER_DISTANCE
                || livingEntity.isInvisibleTo(minecraft.player)
                || livingEntity.getMaxHealth() <= 0.0F) {
            return;
        }

        HealthBarStyle style = HealthBarStyleSelector.barStyle(livingEntity);
        ShieldBarStyle shieldStyle = HealthBarStyleSelector.shieldStyle(livingEntity);
        HealthBarBadgeStyle badgeStyle = HealthBarStyleSelector.badgeStyle(livingEntity);
        HealthBarLayout layout = HealthBarLayout.create(livingEntity, style, shieldStyle, badgeStyle);

        poseStack.pushPose();
        layout.applyEntityTransform(poseStack, minecraft.getEntityRenderDispatcher().cameraOrientation());
        HealthBarContext context = new HealthBarContext(
                livingEntity, layout, style, shieldStyle, badgeStyle, poseStack, buffer, partialTick);
        for (HealthBarLayer layer : HealthBarLayerRegistry.badgeLayers()) {
            layer.render(context);
            buffer.endBatch();
        }
        poseStack.popPose();
    }
}
