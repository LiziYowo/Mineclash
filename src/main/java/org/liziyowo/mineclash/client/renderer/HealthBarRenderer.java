package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.layer.BarFillLayer;
import org.liziyowo.mineclash.client.healthbar.layer.BarTrackLayer;
import org.liziyowo.mineclash.client.healthbar.layer.LevelBadgeLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ShieldBarLayer;

import java.util.List;

/**
 * 生物头顶 HUD 渲染入口。
 *
 * <p>几何部分在 {@code AFTER_TRANSLUCENT_BLOCKS} 阶段绘制，避免被水面等半透明方块染色；
 * 等级牌由 {@code EntityRenderDispatcherMixin} 在实体渲染主循环内绘制，因为 Iris 只在该阶段
 * 更新原版文字 shader。两条路径共用 {@link HealthBarLayout} 的锚点、缩放与颜色，修复了此前
 * 狂暴时血条缩放而等级牌未缩放造成的错位。</p>
 */
public class HealthBarRenderer {

    private static final double RENDER_DISTANCE = 32.0D;
    private static final HealthBarStyle STYLE = HealthBarStyle.DEFAULT;
    private static final List<HealthBarLayer> BAR_LAYERS = List.of(
            new BarTrackLayer(),
            new BarFillLayer(),
            new ShieldBarLayer()
    );
    private static final List<HealthBarLayer> BADGE_LAYERS = List.of(
            new LevelBadgeLayer()
    );

    /** AFTER_TRANSLUCENT_BLOCKS 阶段绘制血条与护盾条（x、y、z 为实体相对相机位置）。 */
    public static void hookRender(
            Entity entity,
            PoseStack poseStack,
            MultiBufferSource buffer,
            float partialTick,
            double x,
            double y,
            double z
    ) {
        if (!CRConfig.ENABLE_HEALTH_DISPLAY.get() || !CRConfig.ENABLE_HEALTH_BAR.get()) {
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

        HealthBarLayout layout = HealthBarLayout.create(livingEntity, STYLE);
        if (!layout.showBars()) {
            return;
        }

        poseStack.pushPose();
        layout.applyWorldTransform(poseStack, x, y, z,
                minecraft.getEntityRenderDispatcher().cameraOrientation());
        HealthBarContext context = new HealthBarContext(livingEntity, layout, STYLE, poseStack, buffer, partialTick);
        for (HealthBarLayer layer : BAR_LAYERS) {
            layer.render(context);
        }
        poseStack.popPose();
    }

    /**
     * 实体渲染主循环内绘制等级牌（贴图徽记 + 等级数字），由
     * {@code EntityRenderDispatcherMixin} 在 {@code renderer.render} 之后调用（poseStack
     * 已定位到实体位置）。等级数字走原版文字管线，Iris 在该阶段才会正常更新其 uniforms。
     */
    public static void hookRenderBadge(
            Entity entity,
            PoseStack poseStack,
            MultiBufferSource buffer,
            float partialTick
    ) {
        if (!CRConfig.ENABLE_HEALTH_DISPLAY.get() || !CRConfig.ENABLE_LEVEL_BADGE.get()) {
            return;
        }
        if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive()) {
            return;
        }
        if (livingEntity instanceof Player player && player.isLocalPlayer()) {
            return;
        }
        // 盔甲架也是 LivingEntity，但它不是战斗单位，不参与等级系统
        if (livingEntity instanceof ArmorStand) {
            return;
        }

        // 等级挂在 LivingEntity 上，所有生物（含原版生物）都会显示等级牌
        int level = CRLeveled.of(livingEntity);
        if (level <= 1 && !CRConfig.ALWAYS_RENDER_LEVEL.get()) {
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

        HealthBarLayout layout = HealthBarLayout.create(livingEntity, STYLE);
        poseStack.pushPose();
        layout.applyEntityTransform(poseStack,
                minecraft.getEntityRenderDispatcher().cameraOrientation());
        HealthBarContext context = new HealthBarContext(livingEntity, layout, STYLE, poseStack, buffer, partialTick);
        for (HealthBarLayer layer : BADGE_LAYERS) {
            layer.render(context);
        }
        poseStack.popPose();
    }
}
