package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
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
 * 在 AFTER_LEVEL 采样一次可见单位，先画所有血槽，再画徽章和数字。
 * 内建图集合并同类绘制，逐层提交使附属图层和旧资源包仍按注册顺序叠放。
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
        AABB bounds = localPlayer.getBoundingBox().inflate(RENDER_DISTANCE);
        for (LivingEntity livingEntity : level.getEntitiesOfClass(LivingEntity.class, bounds)) {
            if (livingEntity == localPlayer || !livingEntity.isAlive()) continue;
            if (localPlayer.distanceToSqr(livingEntity) > RENDER_DISTANCE * RENDER_DISTANCE) continue;
            if (frustum != null && !frustum.isVisible(livingEntity.getBoundingBox().inflate(1))) continue;
            if (livingEntity.isInvisibleTo(localPlayer)) {
                continue;
            }
            if (livingEntity.getMaxHealth() <= 0.0F) {
                continue;
            }

            HealthBarStyle style = HealthBarStyleSelector.barStyle(livingEntity);
            ShieldBarStyle shieldStyle = HealthBarStyleSelector.shieldStyle(livingEntity);
            HealthBarBadgeStyle badgeStyle = HealthBarStyleSelector.badgeStyle(livingEntity);
            HealthBarLayout layout = HealthBarLayout.create(livingEntity, style, shieldStyle, badgeStyle, partialTick);

            if (!layout.showBars() && (!layout.showBadge() || livingEntity instanceof ArmorStand)) continue;
            double x = Mth.lerp(partialTick, livingEntity.xOld, livingEntity.getX()) - cameraPos.x;
            double y = Mth.lerp(partialTick, livingEntity.yOld, livingEntity.getY()) - cameraPos.y;
            double z = Mth.lerp(partialTick, livingEntity.zOld, livingEntity.getZ()) - cameraPos.z;
            PoseStack poseStack = new PoseStack();
            layout.applyWorldTransform(poseStack, x, y, z, cameraOrientation);
            contexts.add(new HealthBarContext(
                    livingEntity, layout, style, shieldStyle, badgeStyle, poseStack, buffer, partialTick));
        }

        if (contexts.isEmpty()) return;
        // 远处的先交给顶点缓冲。重叠时，距离观察者最近的等级牌在最上面。
        if (contexts.size() > 1) contexts.sort(java.util.Comparator.comparingDouble(
                (HealthBarContext entry) -> entry.entity().distanceToSqr(cameraPos)).reversed());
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
