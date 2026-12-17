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
import org.liziyowo.mineclash.client.healthbar.HealthBarAlphaBuffer;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarFade;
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
        List<HealthBarContext> renderContexts = new ArrayList<>();
        // 额外保留一圈供越界实体淡出，不逐帧遍历整个客户端世界。
        AABB bounds = localPlayer.getBoundingBox().inflate(RENDER_DISTANCE + 4);
        for (LivingEntity livingEntity : level.getEntitiesOfClass(LivingEntity.class, bounds)) {
            if (livingEntity == localPlayer || livingEntity.isInvisibleTo(localPlayer)) continue;
            if (livingEntity.getMaxHealth() <= 0.0F) {
                continue;
            }
            boolean visible = isVisible(livingEntity, frustum, localPlayer);
            // 已离开视野或死亡的实体，只要淡出尚未结束，也继续生成上下文。
            if (!visible && !HealthBarFade.isPresenceActive(livingEntity)) {
                continue;
            }
            HealthBarFade.updatePresence(livingEntity, visible);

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
            HealthBarContext context = new HealthBarContext(
                    livingEntity, layout, style, shieldStyle, badgeStyle, poseStack, buffer, partialTick);
            renderContexts.add(context);
        }

        if (renderContexts.isEmpty()) return;
        // 近处的牌最后绘制，避免被远处的血条挡住。
        if (renderContexts.size() > 1) renderContexts.sort(java.util.Comparator.comparingDouble(
                (HealthBarContext entry) -> entry.entity().distanceToSqr(cameraPos)).reversed());
        List<HealthBarContext> barContexts = new ArrayList<>();
        List<HealthBarContext> badgeContexts = new ArrayList<>();
        for (HealthBarContext context : renderContexts) {
            float presence = HealthBarFade.presenceAlpha(context.entity());
            if (presence <= 0.0F) {
                continue;
            }
            if (context.layout().showBars()) {
                float barAlpha = context.layout().barAlpha() * presence;
                if (barAlpha > 0.0F) {
                    barContexts.add(scaledContext(context, barAlpha));
                }
            }
            if (!(context.entity() instanceof ArmorStand)) {
                badgeContexts.add(scaledContext(context, presence));
            }
        }

        boolean drawBars = CRConfig.ENABLE_HEALTH_BAR.get();
        for (HealthBarLayer layer : HealthBarLayerRegistry.barLayers()) {
            if (drawBars) {
                for (HealthBarContext context : barContexts) {
                    layer.render(context);
                }
            }
            buffer.endBatch();
        }

        for (HealthBarLayer layer : HealthBarLayerRegistry.badgeLayers()) {
            for (HealthBarContext context : badgeContexts) {
                layer.render(context);
            }
            buffer.endBatch();
        }
    }

    private static boolean isVisible(LivingEntity entity, Frustum frustum, Player localPlayer) {
        if (frustum != null && !frustum.isVisible(entity.getBoundingBox().inflate(1.0D))) {
            return false;
        }
        if (!entity.isAlive()) {
            return false;
        }
        if (localPlayer.distanceToSqr(entity) > RENDER_DISTANCE * RENDER_DISTANCE) {
            return false;
        }
        return true;
    }

    private static HealthBarContext scaledContext(HealthBarContext context, float alpha) {
        if (alpha >= 0.999F) {
            return context;
        }
        return context.withBuffer(new HealthBarAlphaBuffer(context.buffer(), alpha));
    }

}
