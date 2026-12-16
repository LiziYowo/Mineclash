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

import java.util.ArrayList;
import java.util.List;

/**
 * 生物头顶 HUD 渲染入口。
 *
 * <p>血条和护盾条在 {@code AFTER_LEVEL} 阶段绘制，晚于水、云和天气；等级牌与生命数字也在
 * 该阶段通过自定义 MC 字形着色器绘制，不再依赖实体渲染阶段和原版文字 shader。
 * 由于资源使用独立贴图，不能再依赖同一 RenderType 的顶点顺序：这里先收集可见实体上下文，
 * 再按图层顺序逐层渲染，并在每层结束后强制 flush，从而保证叠放顺序确定。</p>
 *
 * <p>等级牌和数字使用原版 MC 字体；底图/装饰层/文字层同样按注册顺序分批绘制。</p>
 */
public class HealthBarRenderer {
    private static final double RENDER_DISTANCE = 32.0D;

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
