package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.PlayerTeam;
import org.joml.Quaternionf;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.client.renderer.RageScale;
import org.liziyowo.mineclash.entity.mob.ShieldedMob;

/**
 * 同一实体在后两阶段渲染共用的布局结果。
 *
 * <p>血条几何（AFTER_TRANSLUCENT_BLOCKS）与等级牌（实体渲染主循环）分别调用
 * {@link #create(LivingEntity, HealthBarStyle, ShieldBarStyle)}，因此锚点高度、狂暴缩放、
 * 等级与颜色必须完全由这里统一计算，避免两条渲染路径各自推进或漏掉缩放。</p>
 */
public final class HealthBarLayout {
    private static final double ANCHOR_OFFSET = 0.4D;
    private static final float BASE_SCALE = 0.025F;

    private static final int SHIELD_COLOR = 0xFFCCCCCC;
    private static final int BADGE_BG_COLOR = 0xFF66AAFF;
    private static final float GRADIENT_SATURATION = 0.8F;
    private static final float GRADIENT_VALUE = 0.9F;

    private final float anchorY;
    private final float scale;
    private final float barWidth;
    private final float hpTop;
    private final float shieldTop;
    private final float componentHeight;
    private final float healthRatio;
    private final float healthTrail;
    private final float shieldRatio;
    private final float shieldTrail;
    private final boolean hasShield;
    private final boolean showBars;
    private final boolean evolved;
    private final float hitFlash;
    private final float shieldBreak;
    private final int level;
    private final int hpColor;
    private final int shieldColor;
    private final int badgeColor;

    private HealthBarLayout(
            float anchorY,
            float scale,
            float barWidth,
            float hpTop,
            float shieldTop,
            float componentHeight,
            float healthRatio,
            float healthTrail,
            float shieldRatio,
            float shieldTrail,
            boolean hasShield,
            boolean showBars,
            boolean evolved,
            float hitFlash,
            float shieldBreak,
            int level,
            int hpColor,
            int shieldColor,
            int badgeColor
    ) {
        this.anchorY = anchorY;
        this.scale = scale;
        this.barWidth = barWidth;
        this.hpTop = hpTop;
        this.shieldTop = shieldTop;
        this.componentHeight = componentHeight;
        this.healthRatio = healthRatio;
        this.healthTrail = healthTrail;
        this.shieldRatio = shieldRatio;
        this.shieldTrail = shieldTrail;
        this.hasShield = hasShield;
        this.showBars = showBars;
        this.evolved = evolved;
        this.hitFlash = hitFlash;
        this.shieldBreak = shieldBreak;
        this.level = level;
        this.hpColor = hpColor;
        this.shieldColor = shieldColor;
        this.badgeColor = badgeColor;
    }

    public static HealthBarLayout create(LivingEntity entity, HealthBarStyle barStyle, ShieldBarStyle shieldStyle) {
        float maxHealth = entity.getMaxHealth();
        float actualHealthRatio = Mth.clamp(entity.getHealth() / maxHealth, 0.0F, 1.0F);
        float actualShieldRatio = shieldRatioOf(entity, maxHealth);
        boolean actualHasShield = actualShieldRatio > 0.0F;
        HealthBarAnimation.Snapshot animation = HealthBarAnimation.update(
                entity, actualHealthRatio, actualShieldRatio, actualHasShield);
        float healthRatio = animation.healthRatio();
        float shieldRatio = animation.shieldRatio();
        boolean hasShield = animation.shieldVisible();

        boolean showBars = CRConfig.ENABLE_HEALTH_BAR.get()
                && (healthRatio < 1.0F
                || animation.healthTrail() < 1.0F
                || hasShield
                || CRConfig.ALWAYS_RENDER_HEALTH_BAR.get()
                || barStyle.showWhenFull());

        float barWidth = barStyle.width();
        float hpHeight = barStyle.showAsShield() ? shieldStyle.height() : barStyle.barHeight();
        float hpTop = -hpHeight;
        float shieldTop = hasShield ? hpTop - shieldStyle.gap() - shieldStyle.height() : 0.0F;
        float componentTop = hasShield ? shieldTop : hpTop;
        float componentHeight = -componentTop;

        float rageScale = RageScale.forEntity(entity);
        float anchorY = (float) ((entity.getBbHeight() + ANCHOR_OFFSET) * rageScale);
        float scale = BASE_SCALE * rageScale;

        Integer teamColor = CRConfig.USE_TEAM_COLOR_FOR_BAR.get() ? getTeamColor(entity) : null;
        int hpColor = teamColor != null ? teamColor : healthGradientColor(actualHealthRatio);
        int shieldColor = teamColor != null ? teamColor : SHIELD_COLOR;
        int badgeColor = barStyle.badge().colorMode() == HealthBarStyle.BadgeColorMode.FIXED
                ? barStyle.badge().color()
                : (teamColor != null ? teamColor : BADGE_BG_COLOR);

        return new HealthBarLayout(
                anchorY,
                scale,
                barWidth,
                hpTop,
                shieldTop,
                componentHeight,
                healthRatio,
                animation.healthTrail(),
                shieldRatio,
                animation.shieldTrail(),
                hasShield,
                showBars,
                HealthBarStyleSelector.isEvolved(entity),
                animation.hitFlash(),
                animation.shieldBreak(),
                CRLeveled.of(entity),
                hpColor,
                shieldColor,
                badgeColor
        );
    }

    /** 把已平移到实体的 PoseStack 放到血条/等级牌的屏幕对齐空间中。 */
    public void applyWorldTransform(PoseStack poseStack, double x, double y, double z, Quaternionf cameraOrientation) {
        poseStack.translate(x, y + anchorY, z);
        poseStack.mulPose(cameraOrientation);
        poseStack.scale(scale, -scale, scale);
    }

    /** 等级牌/文字阶段 PoseStack 已经位于实体原点，只叠加锚点高度与朝向、缩放。 */
    public void applyEntityTransform(PoseStack poseStack, Quaternionf cameraOrientation) {
        poseStack.translate(0.0D, anchorY, 0.0D);
        poseStack.mulPose(cameraOrientation);
        poseStack.scale(scale, -scale, scale);
    }

    public float barLeft() {
        return -barWidth / 2.0F;
    }

    public float barWidth() {
        return barWidth;
    }

    public float hpTop() {
        return hpTop;
    }

    public float shieldTop() {
        return shieldTop;
    }

    public float componentHeight() {
        return componentHeight;
    }

    public float healthRatio() {
        return healthRatio;
    }

    public float healthTrail() {
        return healthTrail;
    }

    public float shieldRatio() {
        return shieldRatio;
    }

    public float shieldTrail() {
        return shieldTrail;
    }

    public boolean hasShield() {
        return hasShield;
    }

    public boolean showBars() {
        return showBars;
    }

    public boolean evolved() {
        return evolved;
    }

    public float hitFlash() {
        return hitFlash;
    }

    public float shieldBreak() {
        return shieldBreak;
    }

    public int level() {
        return level;
    }

    public int hpColor() {
        return hpColor;
    }

    public int shieldColor() {
        return shieldColor;
    }

    public int badgeColor() {
        return badgeColor;
    }

    private static float shieldRatioOf(LivingEntity livingEntity, float maxHealth) {
        if (livingEntity instanceof ShieldedMob shieldedMob && !shieldedMob.isShieldBroken()) {
            return Mth.clamp(shieldedMob.getShieldHealth() / maxHealth, 0.0F, 1.0F);
        }
        return 0.0F;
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
        float r;
        float g;
        float b;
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
}
