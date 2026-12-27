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
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayers;

import java.util.ArrayList;
import java.util.List;

/**
 * 血条、附加生命层条与等级牌共用的布局结果。
 */
public final class HealthBarLayout {
    /** 主血条与过量血条之间的黑色分隔线宽（界面像素）。 */
    public static final float EXCESS_DIVIDER_WIDTH = 1.0F;

    private static final float BASE_SCALE = 0.025F;

    private static final int SHIELD_COLOR = 0xFFCCCCCC;
    private static final int BADGE_BG_COLOR = 0xFF66AAFF;
    private static final float GRADIENT_SATURATION = 0.8F;
    private static final float GRADIENT_VALUE = 0.9F;
    private static final float FULL_EPSILON = 1.0E-3F;
    private static final float ACTUAL_EPSILON = 1.0E-5F;

    private final float anchorY;
    private final float scale;
    private final float barLeft;
    private final float barWidth;
    private final float hpTop;
    private final float componentHeight;
    private final float healthRatio;
    private final float healthTrail;
    private final List<LayerBar> layerBars;
    private final float excessTrackWidth;
    private final float excessFillWidth;
    private final int excessColor;
    private final int excessTrailColor;
    private final float barAlpha;
    private final float reveal;
    private final boolean showBars;
    private final float hitFlash;
    private final int level;
    private final int hpColor;
    private final int badgeColor;
    private final boolean boosted;

    private HealthBarLayout(
            float anchorY,
            float scale,
            float barLeft,
            float barWidth,
            float hpTop,
            float componentHeight,
            float healthRatio,
            float healthTrail,
            List<LayerBar> layerBars,
            float excessTrackWidth,
            float excessFillWidth,
            int excessColor,
            int excessTrailColor,
            float barAlpha,
            float reveal,
            boolean showBars,
            float hitFlash,
            int level,
            int hpColor,
            int badgeColor,
            boolean boosted
    ) {
        this.anchorY = anchorY;
        this.scale = scale;
        this.barLeft = barLeft;
        this.barWidth = barWidth;
        this.hpTop = hpTop;
        this.componentHeight = componentHeight;
        this.healthRatio = healthRatio;
        this.healthTrail = healthTrail;
        this.layerBars = List.copyOf(layerBars);
        this.excessTrackWidth = excessTrackWidth;
        this.excessFillWidth = excessFillWidth;
        this.excessColor = excessColor;
        this.excessTrailColor = excessTrailColor;
        this.barAlpha = barAlpha;
        this.reveal = reveal;
        this.showBars = showBars;
        this.hitFlash = hitFlash;
        this.level = level;
        this.hpColor = hpColor;
        this.badgeColor = badgeColor;
        this.boosted = boosted;
    }

    public static HealthBarLayout create(LivingEntity entity, HealthBarStyle barStyle, ShieldBarStyle shieldStyle,
                                         HealthBarBadgeStyle badgeStyle) {
        float maxHealth = entity.getMaxHealth();
        List<HealthLayer> layers = HealthLayers.layers(entity);
        // 计入生命的层已经反映在实体的 getHealth()；主血条只显示本体生命，过量部分单独画在血条右侧。
        float countedLayerAmount = HealthLayers.countedHealth(entity);
        float actualHealthRatio = Mth.clamp((entity.getHealth() - countedLayerAmount) / maxHealth, 0.0F, 1.0F);

        // 可见性必须参考实体的真实状态：动画延迟、拖尾门槛不能把仍在掉血的 HUD 短暂判成全满。
        boolean actualBaseHealthIncomplete = actualHealthRatio < 1.0F - ACTUAL_EPSILON;
        boolean hasActualIncompleteLayer = false;
        boolean hasBrokenShield = false;
        float actualExcessRatio = 0.0F;
        float excessCapacityRatio = 0.0F;
        for (HealthLayer layer : layers) {
            if (!layer.isHudVisible()) {
                continue;
            }
            if (layer.hud().rightExtension() && maxHealth > 0.0F) {
                float capacity = Math.max(0.0F, layer.capacity());
                excessCapacityRatio += capacity / maxHealth;
                actualExcessRatio += Mth.clamp(layer.amount(), 0.0F, capacity) / maxHealth;
            }
            // 护盾已经破碎时仍保留 HUD，至少显示本体血条。
            if (layer.hud().shieldStyle() && layer.isBroken()) {
                hasBrokenShield = true;
                continue;
            }
            float capacity = layer.capacity();
            // 仍可用的生命层只要有实际损耗，就不能依赖动画值来判断 HUD 是否需要显示。
            if (layer.isUsable() && capacity > 0.0F
                    && layer.amount() < capacity - capacity * ACTUAL_EPSILON) {
                hasActualIncompleteLayer = true;
            }
        }
        // 本体与右侧额外生命按一条总血条驱动填充和拖尾，再在布局中拆回主段与右侧段。
        float actualTotalHealthRatio = actualHealthRatio + actualExcessRatio;
        HealthBarAnimation.Snapshot animation = HealthBarAnimation.update(
                entity, actualTotalHealthRatio, layers);
        float totalDisplayRatio = animation.healthRatio();
        float totalTrailRatio = animation.healthTrail();
        float healthRatio = Mth.clamp(totalDisplayRatio, 0.0F, 1.0F);
        float mainHealthTrail = Mth.clamp(totalTrailRatio, 0.0F, 1.0F);
        float excessDisplayRatio = Mth.clamp(totalDisplayRatio - 1.0F, 0.0F, excessCapacityRatio);
        float excessTrailRatio = Mth.clamp(totalTrailRatio - 1.0F, 0.0F, excessCapacityRatio);
        boolean combinedAnimationUnsettled =
                Math.abs(totalDisplayRatio - actualTotalHealthRatio) > FULL_EPSILON
                        || Math.abs(totalTrailRatio - actualTotalHealthRatio) > FULL_EPSILON;

        Integer teamColor = CRConfig.USE_TEAM_COLOR_FOR_BAR.get() ? getTeamColor(entity) : null;
        int extraLayerColor = teamColor != null ? teamColor : SHIELD_COLOR;
        int hpColor = teamColor != null ? teamColor : healthGradientColor(actualHealthRatio);
        int excessColor = brightenColor(hpColor, 0.32F);
        int excessTrailColor = withAlpha(brightenColor(excessColor, 0.45F), 0xC8);

        float fullBarWidth = barStyle.width();
        float hpHeight = barStyle.showAsShield() ? shieldStyle.height() : barStyle.barHeight();
        float hpTop = -hpHeight;

        List<LayerBar> layerBars = new ArrayList<>();
        boolean hasIncompleteLayer = false;
        float stackTop = hpTop;
        for (HealthBarAnimation.LayerSnapshot layer : animation.layers()) {
            if (layer.hud().rightExtension()) {
                continue;
            }
            if (!layer.visible()) {
                continue;
            }
            if (layer.ratio() < 1.0F - FULL_EPSILON || layer.trail() < 1.0F - FULL_EPSILON) {
                hasIncompleteLayer = true;
            }
            stackTop = stackTop - shieldStyle.gap() - shieldStyle.height();
            layerBars.add(new LayerBar(
                    stackTop,
                    layer.ratio(),
                    layer.trail(),
                    extraLayerColor,
                    layer.hitFlash()
            ));
        }
        boolean hasExtraBars = !layerBars.isEmpty();
        float componentTop = hasExtraBars ? layerBars.get(layerBars.size() - 1).top() : hpTop;
        float componentHeight = -componentTop;

        // 过量条外接在主血条右侧，和总血条一起连续伸缩，不再保留最小长度。
        float excessFillWidth = excessDisplayRatio > 0.0F
                ? fullBarWidth * excessDisplayRatio
                : 0.0F;
        float excessTrackRatio = Math.max(excessTrailRatio, excessDisplayRatio);
        float excessTrackWidth = excessTrackRatio > 0.0F
                ? fullBarWidth * excessTrackRatio
                : 0.0F;
        excessFillWidth = Math.min(excessFillWidth, excessTrackWidth);
        boolean baseHealthIncomplete = healthRatio < 1.0F - FULL_EPSILON
                || mainHealthTrail < 1.0F - FULL_EPSILON;
        boolean barsWanted = CRConfig.ENABLE_HEALTH_BAR.get()
                && (actualBaseHealthIncomplete
                || baseHealthIncomplete
                || hasActualIncompleteLayer
                || hasBrokenShield
                || combinedAnimationUnsettled
                || hasIncompleteLayer
                || CRConfig.ALWAYS_RENDER_HEALTH_BAR.get()
                || barStyle.showWhenFull());
        float barAlpha = HealthBarFade.updateBar(entity, barsWanted);
        boolean showBars = barsWanted || barAlpha > 0.0F;

        int level = CRLeveled.of(entity);
        float reveal = barAlpha * HealthBarFade.presenceAlpha(entity);
        float badgeWidth = HealthBarBadgeMetrics.badgeWidth(level, badgeStyle);
        float centeredBarLeft = badgeWidth / 2.0F + badgeStyle.gap();
        float finalBarLeft = -fullBarWidth / 2.0F;
        float barLeft = Mth.lerp(reveal, centeredBarLeft, finalBarLeft);
        float barWidth = fullBarWidth * reveal;
        excessTrackWidth *= reveal;
        excessFillWidth *= reveal;

        float rageScale = RageScale.forEntity(entity);
        float anchorY = (float) ((entity.getBbHeight() + barStyle.anchorOffset()) * rageScale);
        float scale = BASE_SCALE * rageScale * barStyle.scale();

        int badgeColor = badgeStyle.colorMode() == HealthBarBadgeStyle.BadgeColorMode.FIXED
                ? badgeStyle.color()
                : (teamColor != null ? teamColor : BADGE_BG_COLOR);
        boolean boosted = HealthBarStyleSelector.isBoosted(entity);

        return new HealthBarLayout(
                anchorY,
                scale,
                barLeft,
                barWidth,
                hpTop,
                componentHeight,
                healthRatio,
                mainHealthTrail,
                layerBars,
                excessTrackWidth,
                excessFillWidth,
                excessColor,
                excessTrailColor,
                barAlpha,
                reveal,
                showBars,
                animation.healthHitFlash(),
                level,
                hpColor,
                badgeColor,
                boosted
        );
    }

    /** 把已平移到实体的 PoseStack 放到血条/等级牌的屏幕对齐空间中。 */
    public void applyWorldTransform(PoseStack poseStack, double x, double y, double z, Quaternionf cameraOrientation) {
        poseStack.translate(x, y + anchorY, z);
        poseStack.mulPose(cameraOrientation);
        poseStack.scale(scale, -scale, scale);
    }

    public float barLeft() {
        return barLeft;
    }

    public float barWidth() {
        return barWidth;
    }

    public float hpTop() {
        return hpTop;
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

    /** 所有当前可见、堆叠在主血条上方的附加生命层条（如护盾），按从下到上的顺序。 */
    public List<LayerBar> layerBars() {
        return layerBars;
    }

    /** 当前血条是否带过量段；带过量段时主血条填充区的右边界是 1px 分隔线。 */
    public boolean hasExcessExtension() {
        return excessTrackWidth > 0.0F;
    }

    /** 主血条填充区可用宽度；无过量时两侧各留 inset，有过量时右侧改为半条分隔线。 */
    public float mainFillWidth(float inset) {
        float rightInset = hasExcessExtension() ? EXCESS_DIVIDER_WIDTH * 0.5F : inset;
        return barWidth - inset - rightInset;
    }

    /** 主血条右侧过量条的外框宽度；0 表示当前没有过量条。 */
    public float excessTrackWidth() {
        return excessTrackWidth;
    }

    /** 主血条右侧过量条的当前填充外框宽度；宽度已包含描边。 */
    public float excessFillWidth() {
        return excessFillWidth;
    }

    public int excessColor() {
        return excessColor;
    }

    public int excessTrailColor() {
        return excessTrailColor;
    }

    public float barAlpha() {
        return barAlpha;
    }

    /** 血条展开进度：0 为收起在等级牌旁，1 为完全展开。 */
    public float reveal() {
        return reveal;
    }

    public boolean showBars() {
        return showBars;
    }

    public float hitFlash() {
        return hitFlash;
    }

    public int level() {
        return level;
    }

    public int hpColor() {
        return hpColor;
    }

    public int badgeColor() {
        return badgeColor;
    }

    public boolean boosted() {
        return boosted;
    }

    /**
     * 附加生命层的渲染数据。
     */
    public record LayerBar(
            float top,
            float ratio,
            float trail,
            int color,
            float hitFlash
    ) {
    }

    private static Integer getTeamColor(LivingEntity livingEntity) {
        if (!org.liziyowo.mineclash.api.TeamColors.shared()) {
            int rgb = org.liziyowo.mineclash.api.TeamColors.synced(livingEntity);
            if (rgb >= 0) return rgb | 0xff000000;
        }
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

    private static int brightenColor(int color, float amount) {
        float clamped = Mth.clamp(amount, 0.0F, 1.0F);
        int alpha = color & 0xFF000000;
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        red = Math.round(red + (255 - red) * clamped);
        green = Math.round(green + (255 - green) * clamped);
        blue = Math.round(blue + (255 - blue) * clamped);
        return alpha | (red << 16) | (green << 8) | blue;
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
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
