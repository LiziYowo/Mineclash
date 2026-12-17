package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.scores.PlayerTeam;
import org.joml.Quaternionf;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.client.healthbar.layer.BadgeGeometry;
import org.liziyowo.mineclash.client.renderer.RageScale;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.Guard;
import org.liziyowo.mineclash.entity.mob.SkeletonGeneral;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.entity.mob.ShieldedMob;

/** 每帧按单位计算一次。徽章、轨道和数字共用同一个锚点与动画采样。 */
public record HealthBarLayout(
        float anchorY, float scale, float barWidth, float hpTop, float shieldTop, float componentHeight,
        BarMotion.Frame motion, boolean showBars, int level, int hpColor, int shieldColor, int badgeColor,
        boolean overheal, boolean arenaBar, boolean arenaBadge, BadgeGeometry.Box badge) {

    public static HealthBarLayout create(LivingEntity entity, HealthBarStyle bar, ShieldBarStyle armor,
                                         HealthBarBadgeStyle emblem) {
        return create(entity, bar, armor, emblem, 0);
    }

    public static HealthBarLayout create(LivingEntity entity, HealthBarStyle bar, ShieldBarStyle armor,
                                         HealthBarBadgeStyle emblem, float partialTick) {
        float max = Math.max(.01f, entity.getMaxHealth());
        float shield = 0;
        float base = entity.getHealth();
        boolean extra = false;
        if (entity instanceof ShieldedMob unit) {
            extra = unit.isOverheal();
            float points = unit.isShieldBroken() ? 0 : Math.max(0, unit.getShieldHealth());
            if (extra) base -= points;
            float capacity = unit.shieldCapacity();
            shield = points / (capacity > 0 ? capacity : max);
        }
        BarMotion.Frame frame = HealthBarAnimation.sample(entity, base / max, shield, partialTick);
        boolean visible = CRConfig.ENABLE_HEALTH_BAR.get() && (frame.health() < 1 || frame.shieldVisible()
                || frame.pulse() > 0 || CRConfig.ALWAYS_RENDER_HEALTH_BAR.get() || bar.showWhenFull());
        float hpTop = -(bar.showAsShield() ? armor.height() : bar.barHeight());
        float shieldTop = frame.shieldVisible() ? hpTop - armor.gap() - armor.height() : hpTop;
        float rage = RageScale.forEntity(entity, partialTick);
        int color = sideColor(entity);
        int tint = emblem.colorMode() == HealthBarBadgeStyle.BadgeColorMode.FIXED ? emblem.color() : color;
        int level = CRLeveled.of(entity);
        boolean arena = HealthBarStyleManager.arena(bar) &&
                (!frame.shieldVisible() && !bar.showAsShield() || HealthBarStyleManager.arena(armor));
        BadgeGeometry.Box badge = BadgeGeometry.measure(emblem, level, visible, bar.width(), -shieldTop);
        // 羽冠、角和旗尖超出碰撞箱。只抬高标牌，不改变模型或受击范围。
        float clearance = entity instanceof Guard || entity instanceof SkeletonGeneral ? .96f
                : entity instanceof ClashMob || CRLeveled.mode(entity) != LevelMode.NATIVE ? .68f : .46f;
        return new HealthBarLayout((entity.getBbHeight() + clearance) * rage, .025f * rage,
                bar.width(), hpTop, shieldTop, -shieldTop, frame, visible, level,
                color, extra ? 0xFFB082FF : 0xFF86FAFF, tint, extra, arena,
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
        // 无队伍时，原版敌对怪物用红色。不要把星级、剩余血量误读为阵营变化。
        return entity instanceof Enemy && !(entity instanceof ClashMob)
                && CRLeveled.mode(entity) == LevelMode.NATIVE ? 0xFFFF435E : 0xFF29BDFF;
    }

    public void applyWorldTransform(PoseStack stack, double x, double y, double z, Quaternionf camera) {
        stack.translate(x, y + anchorY, z);
        stack.mulPose(camera);
        stack.scale(scale, -scale, scale);
        // 徽章占左侧空间。整组居中，避免高等级的十位数字把条推到一侧。
        if (showBars && showBadge()) stack.translate((badge.width() + badge.gap()) / 2, 0, 0);
    }

    public boolean showBadge() {
        return CRConfig.ENABLE_LEVEL_BADGE.get() && (level > 1 || CRConfig.ALWAYS_RENDER_LEVEL.get());
    }

    public float barLeft() { return -barWidth / 2; }
    public float healthRatio() { return motion.health(); }
    public float healthTrail() { return motion.trail(); }
    public float shieldRatio() { return motion.shield(); }
    public float shieldTrail() { return motion.shieldTrail(); }
    public boolean hasShield() { return motion.shieldVisible(); }
    public float hitFlash() { return motion.hit(); }
}
