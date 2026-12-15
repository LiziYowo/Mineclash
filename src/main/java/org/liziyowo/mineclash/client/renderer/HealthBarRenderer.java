package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.joml.Matrix4f;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.client.renderer.RageScale;
import org.liziyowo.mineclash.entity.mob.ShieldedMob;

/**
 * 生物头顶 HUD 渲染器：血条 / 护盾条在 {@code AFTER_TRANSLUCENT_BLOCKS} 阶段绘制
 * （避免被水面等半透明方块染色）；等级牌由 {@code EntityRenderDispatcherMixin} 在实体渲染
 * 主循环内绘制 —— Iris 仅在该阶段更新原版文字 shader，本阶段文字才可见。
 */
public class HealthBarRenderer {

    private static final float BAR_WIDTH_SHORT = 24.0F;
    private static final float BAR_WIDTH_MEDIUM = 40.0F;
    private static final float BAR_WIDTH_LONG = 56.0F;
    private static final float BAR_WIDTH_LONGEST = 72.0F;
    private static final float HP_BAR_HEIGHT = 4.0F;
    private static final float SHIELD_BAR_HEIGHT = 3.0F;
    private static final float GAP = 1.0F;
    private static final float BORDER = 1.0F;
    private static final int BORDER_COLOR = 0xFF000000;
    private static final float BADGE_PADDING = 2.0F;
    private static final double RENDER_DISTANCE = 32.0D;

    private static final int BG_COLOR = 0xFF333333;
    private static final int SHIELD_BG_COLOR = 0xFF1A3A5C;
    private static final int SHIELD_COLOR = 0xFFCCCCCC;
    private static final int LEVEL_TEXT_COLOR = 0xFFFFFFFF;
    private static final int BADGE_BG_COLOR = 0xFF66AAFF;

    private static final float GRADIENT_SATURATION = 0.8F;
    private static final float GRADIENT_VALUE = 0.9F;

    private static final float FONT_LINE_HEIGHT = 9.0F;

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

        float maxHealth = livingEntity.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }

        float healthRatio = Mth.clamp(livingEntity.getHealth() / maxHealth, 0.0F, 1.0F);
        float shieldRatio = shieldRatioOf(livingEntity, maxHealth);
        boolean hasShield = shieldRatio > 0.0F;

        // 满血且无护盾时血条不显示（除非配置为永远显示；等级牌由 hookRenderBadge 居中显示）
        boolean showBars = healthRatio < 1.0F || hasShield || CRConfig.ALWAYS_RENDER_HEALTH_BAR.get();
        if (!showBars) {
            return;
        }

        // 布局坐标：y 向下为正
        float barWidth = barWidthForHealth(maxHealth);
        float x0 = -barWidth / 2.0F;
        float hpTop = -HP_BAR_HEIGHT;
        float shieldTop = hasShield ? hpTop - GAP - SHIELD_BAR_HEIGHT : 0.0F;
        float componentTop = hasShield ? shieldTop : hpTop;
        float componentHeight = -componentTop;

        // 狂暴放大：血条与等级铭牌共用同一缓动系数，保证二者随体积变化一起上移、一起放大，不分离
        float rageScale = RageScale.forEntity(livingEntity);

        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.translate(0.0D, (livingEntity.getBbHeight() + 0.4D) * rageScale, 0.0D);
        poseStack.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());

        // 与 vanilla 名牌一致。x 必须为正：负 x 会翻转 quad 绕序，被 CULL 剔除（历史 bug）
        float scale = 0.025F * rageScale;
        poseStack.scale(scale, -scale, scale);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(MineClashRenderTypes.HEALTH_BAR);

        // 黑色边框
        drawRect(consumer, matrix, x0 - BORDER, componentTop - BORDER,
                barWidth + BORDER * 2, componentHeight + BORDER * 2, BORDER_COLOR);
        // 血条底
        drawRect(consumer, matrix, x0, hpTop, barWidth, HP_BAR_HEIGHT, BG_COLOR);

        // 血条颜色：默认跟随队伍颜色；关闭后始终用绿→红渐变
        Integer teamColor = CRConfig.USE_TEAM_COLOR_FOR_BAR.get() ? getTeamColor(livingEntity) : null;
        int hpColor = teamColor != null ? teamColor : healthGradientColor(healthRatio);
        int shieldColor = teamColor != null ? teamColor : SHIELD_COLOR;

        // 血条前景：左对齐，掉血时右侧先空（与 vanilla HUD 一致）
        float hpWidth = barWidth * healthRatio;
        if (hpWidth > 0.0F) {
            drawRect(consumer, matrix, x0, hpTop, hpWidth, HP_BAR_HEIGHT, hpColor);
        }

        // 护盾条（血条上方）
        if (hasShield) {
            drawRect(consumer, matrix, x0, shieldTop, barWidth, SHIELD_BAR_HEIGHT, SHIELD_BG_COLOR);
            float shieldWidth = barWidth * shieldRatio;
            if (shieldWidth > 0.0F) {
                drawRect(consumer, matrix, x0, shieldTop, shieldWidth, SHIELD_BAR_HEIGHT, shieldColor);
            }
        }

        poseStack.popPose();
    }

    /**
     * 实体渲染主循环内绘制等级牌（边框 + 背景 + 等级数字），由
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

        float maxHealth = livingEntity.getMaxHealth();
        if (maxHealth <= 0.0F) {
            return;
        }

        float healthRatio = Mth.clamp(livingEntity.getHealth() / maxHealth, 0.0F, 1.0F);
        float shieldRatio = shieldRatioOf(livingEntity, maxHealth);
        boolean hasShield = shieldRatio > 0.0F;
        // 血条实际是否可见：决定等级牌贴血条左侧还是居中
        boolean showBars = CRConfig.ENABLE_HEALTH_BAR.get()
                && (healthRatio < 1.0F || hasShield || CRConfig.ALWAYS_RENDER_HEALTH_BAR.get());

        // 布局（与 hookRender 保持一致）
        float barWidth = barWidthForHealth(maxHealth);
        float x0 = -barWidth / 2.0F;
        float hpTop = -HP_BAR_HEIGHT;
        float shieldTop = hasShield ? hpTop - GAP - SHIELD_BAR_HEIGHT : 0.0F;
        float componentTop = hasShield ? shieldTop : hpTop;
        float componentHeight = -componentTop;

        Font font = minecraft.font;

        Component text = Component.literal(String.valueOf(level)).withStyle(ChatFormatting.BOLD);
        int textWidth = font.width(text);

        // 等级牌背景颜色：默认跟随队伍颜色；关闭队伍颜色后使用默认背景色
        Integer teamColor = CRConfig.USE_TEAM_COLOR_FOR_BAR.get() ? getTeamColor(livingEntity) : null;
        int badgeColor = teamColor != null ? teamColor : BADGE_BG_COLOR;
        float badgeInnerW = textWidth + BADGE_PADDING * 2;
        float badgeInnerH = FONT_LINE_HEIGHT + BADGE_PADDING * 2;
        float badgeW = badgeInnerW + BORDER * 2;
        float badgeH = badgeInnerH + BORDER * 2;

        // 等级牌位置：有血条时贴血条左侧并垂直居中；满血无盾时整体居中
        float badgeRight = showBars ? x0 - BORDER : badgeW / 2.0F;
        float badgeTop = showBars ? -componentHeight / 2.0F - badgeH / 2.0F : -badgeH / 2.0F;
        float badgeLeft = badgeRight - badgeW;

        poseStack.pushPose();
        poseStack.translate(0.0D, livingEntity.getBbHeight() + 0.4D, 0.0D);
        poseStack.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());

        float scale = 0.025F;
        poseStack.scale(scale, -scale, scale);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(MineClashRenderTypes.HEALTH_BAR);

        drawRect(consumer, matrix, badgeLeft, badgeTop, badgeW, badgeH, BORDER_COLOR);
        drawRect(consumer, matrix, badgeLeft + BORDER, badgeTop + BORDER,
                badgeInnerW, badgeInnerH, badgeColor);

        font.drawInBatch(
                text,
                badgeLeft + BORDER + BADGE_PADDING,
                badgeTop + BORDER + BADGE_PADDING,
                LEVEL_TEXT_COLOR,
                false,
                matrix,
                buffer,
                Font.DisplayMode.SEE_THROUGH,
                0x000000,
                LightTexture.FULL_BRIGHT
        );

        poseStack.popPose();
    }

    private static float shieldRatioOf(LivingEntity livingEntity, float maxHealth) {
        if (livingEntity instanceof ShieldedMob shieldedMob && !shieldedMob.isShieldBroken()) {
            return Mth.clamp(shieldedMob.getShieldHealth() / maxHealth, 0.0F, 1.0F);
        }
        return 0.0F;
    }

    private static float barWidthForHealth(float maxHealth) {
        if (maxHealth < 15.0F) {
            return BAR_WIDTH_SHORT;
        }
        if (maxHealth < 60.0F) {
            return BAR_WIDTH_MEDIUM;
        }
        if (maxHealth < 120.0F) {
            return BAR_WIDTH_LONG;
        }
        return BAR_WIDTH_LONGEST;
    }

    private static Integer getTeamColor(LivingEntity livingEntity) {
        PlayerTeam team = livingEntity.getTeam();
        if (team == null) {
            return null;
        }
        ChatFormatting formatting = team.getColor();
        Integer color = formatting != null ? formatting.getColor() : null;
        return color != null ? color | 0xFF000000 : null;
    }

    private static int healthGradientColor(float ratio) {
        float hue = 120.0F * Mth.clamp(ratio, 0.0F, 1.0F);
        return hsvToRgb(hue, GRADIENT_SATURATION, GRADIENT_VALUE);
    }

    private static int hsvToRgb(float hue, float sat, float val) {
        float c = val * sat;
        float x = c * (1.0F - Math.abs((hue / 60.0F) % 2.0F - 1.0F));
        float m = val - c;
        float r, g, b;
        if (hue < 60.0F) {
            r = c;
            g = x;
            b = 0.0F;
        } else if (hue < 120.0F) {
            r = x;
            g = c;
            b = 0.0F;
        } else if (hue < 180.0F) {
            r = 0.0F;
            g = c;
            b = x;
        } else if (hue < 240.0F) {
            r = 0.0F;
            g = x;
            b = c;
        } else if (hue < 300.0F) {
            r = x;
            g = 0.0F;
            b = c;
        } else {
            r = c;
            g = 0.0F;
            b = x;
        }
        return 0xFF000000
                | (int) ((r + m) * 255.0F + 0.5F) << 16
                | (int) ((g + m) * 255.0F + 0.5F) << 8
                | (int) ((b + m) * 255.0F + 0.5F);
    }

    private static void drawRect(
            VertexConsumer consumer,
            Matrix4f matrix,
            float x,
            float y,
            float width,
            float height,
            int color
    ) {
        float alpha = (color >> 24 & 255) / 255.0F;
        float red = (color >> 16 & 255) / 255.0F;
        float green = (color >> 8 & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;

        consumer.addVertex(matrix, x, y + height, 0)
                .setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, x + width, y + height, 0)
                .setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, x + width, y, 0)
                .setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, x, y, 0)
                .setColor(red, green, blue, alpha);
    }
}
