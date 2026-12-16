package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayerRegistry;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyleSelector;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;

/**
 * 生物头顶 HUD 渲染入口。
 *
 * <p>血条、护盾条、等级牌、进化标记和生命数字统一使用图集 {@code atlas.png} 与同一个
 * RenderType，并在世界渲染完成后的 {@code AFTER_LEVEL} 阶段绘制：这样顶点提交顺序就是
 * 最终叠放顺序，也不会再被水面或云层覆盖/染色。数字使用图集字形，不依赖原版文字管线，
 * 因此不再需要把等级牌拆到实体渲染阶段。</p>
 */
public class HealthBarRenderer {

    private static final double RENDER_DISTANCE = 32.0D;

    public static void renderEntity(
            Entity entity,
            PoseStack poseStack,
            MultiBufferSource buffer,
            float partialTick,
            double x,
            double y,
            double z
    ) {
        if (!CRConfig.ENABLE_HEALTH_DISPLAY.get()) {
            return;
        }
        if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive()) {
            return;
        }
        if (livingEntity instanceof Player player && player.isLocalPlayer()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (minecraft.player.distanceToSqr(livingEntity) > RENDER_DISTANCE * RENDER_DISTANCE) {
            return;
        }
        if (livingEntity.isInvisibleTo(minecraft.player)) {
            return;
        }
        if (livingEntity.getMaxHealth() <= 0.0F) {
            return;
        }

        HealthBarStyle style = HealthBarStyleSelector.barStyle(livingEntity);
        ShieldBarStyle shieldStyle = HealthBarStyleSelector.shieldStyle(livingEntity);
        HealthBarLayout layout = HealthBarLayout.create(livingEntity, style, shieldStyle);

        poseStack.pushPose();
        layout.applyWorldTransform(poseStack, x, y, z,
                minecraft.getEntityRenderDispatcher().cameraOrientation());
        HealthBarContext context = new HealthBarContext(
                livingEntity, layout, style, shieldStyle, poseStack, buffer, partialTick);

        if (CRConfig.ENABLE_HEALTH_BAR.get() && layout.showBars()) {
            for (HealthBarLayer layer : HealthBarLayerRegistry.barLayers()) {
                layer.render(context);
            }
        }
        // 盔甲架不是战斗单位，不参与等级牌与生命数字
        if (!(livingEntity instanceof ArmorStand)) {
            for (HealthBarLayer layer : HealthBarLayerRegistry.badgeLayers()) {
                layer.render(context);
            }
        }
        poseStack.popPose();
    }
}
