package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.scores.PlayerTeam;
import org.joml.Quaternionf;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.client.healthbar.layer.BadgeGeometry;
import org.liziyowo.mineclash.client.renderer.RageScale;
import org.liziyowo.mineclash.entity.health.HealthLayerType;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.Guard;
import org.liziyowo.mineclash.entity.mob.SkeletonGeneral;

import java.util.ArrayList;
import java.util.List;

/** 每帧按单位计算一次。徽章、轨道和数字共用一个锚点与动画采样。 */
public record HealthBarLayout(
        float anchorY, float scale, float barLeft, float barWidth, float hpTop, float componentHeight,
        BarMotion.Frame motion, List<LayerBar> layerBars, float overflowTrackWidth, float overflowFillWidth,
        float barAlpha, float reveal, boolean showBars, int level, int hpColor, int badgeColor,
        boolean boosted, boolean arenaBar, boolean arenaBadge, BadgeGeometry.Box badge) {

    public static final float OVERFLOW_DIVIDER_WIDTH = 1;
    public record LayerBar(HealthLayerType type, float top, float ratio, float trail, int color, float hitFlash) {}

    public static HealthBarLayout create(LivingEntity entity, HealthBarStyle bar, ShieldBarStyle armor,
                                         HealthBarBadgeStyle emblem) {
        return create(entity, bar, armor, emblem, 0);
    }

    public static HealthBarLayout create(LivingEntity entity, HealthBarStyle bar, ShieldBarStyle armor,
                                         HealthBarBadgeStyle emblem, float partialTick) {
        var layers = HealthLayers.layers(entity);
        float max = Math.max(.01f, entity.getMaxHealth());
        float base = entity.getHealth();
        // 女巫和皮卡的 getHealth 已经包含额外生命，先扣除，避免在两段中重复显示。
        for (var layer : layers) if (layer.type() == HealthLayerType.OVERFLOW) base -= layer.amount();
        var frame = HealthBarAnimation.sample(entity, base / max, layers, partialTick);

        float hpTop = -(bar.showAsShield() ? armor.height() : bar.barHeight());
        float top = hpTop, extra = 0, trail = 0;
        List<LayerBar> shields = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            var layer = frame.layers().get(i);
            if (!layer.visible()) continue;
            if (layer.type() == HealthLayerType.OVERFLOW) {
                // 层内按独立上限归一化，右侧长度再换回主血条的比例。
                float capacity = Math.max(0, layers.get(i).maxAmount()) / max;
                extra += layer.ratio() * capacity;
                trail += layer.trail() * capacity;
            } else {
                top -= armor.gap() + armor.height();
                shields.add(new LayerBar(layer.type(), top, layer.ratio(), layer.trail(), 0xFF86FAFF, layer.hit()));
            }
        }
        boolean arena = HealthBarStyleManager.arena(bar)
                && (shields.isEmpty() && !bar.showAsShield() || HealthBarStyleManager.arena(armor));

        boolean wanted = CRConfig.ENABLE_HEALTH_BAR.get() && (frame.health() < 1 || frame.trail() < 1
                || !shields.isEmpty() || extra > 0 || trail > 0 || frame.pulse() > 0
                || CRConfig.ALWAYS_RENDER_HEALTH_BAR.get() || bar.showWhenFull());
        float alpha = HealthBarFade.updateBar(entity, wanted);
        float reveal = alpha * HealthBarFade.presenceAlpha(entity);
        int level = CRLeveled.of(entity);
        boolean hasBadge = showBadge(level);
        // 折起时等级牌回到中心。完全展开时让等级牌和主血条整体居中，溢出向右延长。
        float badgeWidth = hasBadge ? HealthBarBadgeMetrics.badgeWidth(level, emblem) : 0;
        float gap = hasBadge ? emblem.gap() : 0;
        float left = Mth.lerp(reveal, badgeWidth * .5f + gap, (badgeWidth + gap - bar.width()) * .5f);
        var badge = BadgeGeometry.measure(emblem, level, left, -top * reveal);
        float fillWidth = extra > 0 ? Math.max(bar.width() * extra, -hpTop) * reveal : 0;
        float trailWidth = trail > 0 ? Math.max(bar.width() * trail, -hpTop) * reveal : 0;

        int color = sideColor(entity);
        int tint = emblem.colorMode() == HealthBarBadgeStyle.BadgeColorMode.FIXED ? emblem.color() : color;
        float rage = RageScale.forEntity(entity, partialTick);
        // 羽冠、角和旗尖超出碰撞箱。只抬高标牌，不改变模型或受击范围。
        float clearance = entity instanceof Guard || entity instanceof SkeletonGeneral ? .96f
                : entity instanceof ClashMob || CRLeveled.mode(entity) != LevelMode.NATIVE ? .68f : .46f;
        return new HealthBarLayout((entity.getBbHeight() + clearance) * rage, .025f * rage,
                left, bar.width() * reveal, hpTop, -top, frame, List.copyOf(shields),
                Math.max(fillWidth, trailWidth), fillWidth, alpha, reveal, wanted || alpha > 0,
                level, color, tint, HealthBarStyleSelector.isBoosted(entity), arena,
                HealthBarStyleManager.arena(emblem), badge);
    }

    private static int sideColor(LivingEntity entity) {
        PlayerTeam team = entity.getTeam();
        if (team != null && CRConfig.USE_TEAM_COLOR_FOR_BAR.get()) {
            ChatFormatting color = team.getColor();
            if (color == ChatFormatting.RED || color == ChatFormatting.DARK_RED) return 0xFFFF435E;
            if (color == ChatFormatting.BLUE || color == ChatFormatting.DARK_BLUE) return 0xFF29BDFF;
            if (color != null && color.getColor() != null) return color.getColor() | 0xFF000000;
        }
        return entity instanceof Enemy && !(entity instanceof ClashMob)
                && CRLeveled.mode(entity) == LevelMode.NATIVE ? 0xFFFF435E : 0xFF29BDFF;
    }

    public void applyWorldTransform(PoseStack stack, double x, double y, double z, Quaternionf camera) {
        stack.translate(x, y + anchorY, z);
        stack.mulPose(camera);
        stack.scale(scale, -scale, scale);
    }

    private static boolean showBadge(int level) {
        return CRConfig.ENABLE_LEVEL_BADGE.get() && (level > 1 || CRConfig.ALWAYS_RENDER_LEVEL.get());
    }

    public boolean showBadge() { return showBadge(level); }
    public float healthRatio() { return motion.health(); }
    public float healthTrail() { return motion.trail(); }
    public float hitFlash() { return motion.hit(); }
    public boolean hasOverflowExtension() { return overflowTrackWidth > 0; }
    public int overflowColor() { return 0xFFBFA0FF; }
    public int overflowTrailColor() { return 0xFFD7CBFF; }

    public float mainFillWidth(float inset) {
        return Math.max(0, barWidth - inset - (hasOverflowExtension() ? OVERFLOW_DIVIDER_WIDTH * .5f : inset));
    }
}
