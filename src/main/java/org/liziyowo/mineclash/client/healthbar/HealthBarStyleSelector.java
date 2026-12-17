package org.liziyowo.mineclash.client.healthbar;

import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.api.LevelMode;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.building.CrownTower;
import org.liziyowo.mineclash.entity.building.KingTower;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.ShieldedMob;

import java.util.List;

/**
 * 按实体上下文选择血条、护盾条和等级牌样式。
 */
public final class HealthBarStyleSelector {

    private HealthBarStyleSelector() {
    }

    public static HealthBarStyle barStyle(LivingEntity entity) {
        ResourceLocation overrideId = HealthBarOverrides.getBarStyleOverride(entity);
        if (overrideId != null) {
            HealthBarStyle override = HealthBarStyleManager.barStyle(overrideId);
            if (override != null) {
                return override;
            }
        }
        List<HealthBarStyle> styles = HealthBarStyleManager.barStyles();
        if (isTower(entity)) {
            for (HealthBarStyle style : styles) {
                if (style.tower()) {
                    return style;
                }
            }
        }

        float maxHealth = entity.getMaxHealth();
        boolean hero = isHero(entity);
        for (HealthBarStyle style : styles) {
            if (!style.tower() && (style.minMaxHealth() <= maxHealth
                    || hero && HealthBarStyleManager.arena(style) && style.segments() == 1)) {
                return style;
            }
        }
        return styles.isEmpty() ? HealthBarStyle.DEFAULT : styles.get(0);
    }

    public static ShieldBarStyle shieldStyle(LivingEntity entity) {
        ResourceLocation overrideId = HealthBarOverrides.getShieldStyleOverride(entity);
        if (overrideId != null) {
            ShieldBarStyle override = HealthBarStyleManager.shieldStyle(overrideId);
            if (override != null) {
                return override;
            }
        }
        List<ShieldBarStyle> styles = HealthBarStyleManager.shieldStyles();
        return styles.isEmpty() ? ShieldBarStyle.DEFAULT : styles.get(0);
    }

    public static HealthBarBadgeStyle badgeStyle(LivingEntity entity) {
        ResourceLocation overrideId = HealthBarOverrides.getBadgeStyleOverride(entity);
        if (overrideId != null) {
            HealthBarBadgeStyle override = HealthBarStyleManager.badgeStyle(overrideId);
            if (override != null) {
                return override;
            }
        }
        boolean tower = isTower(entity);
        boolean hero = isHero(entity);
        boolean evolved = isEvolved(entity);
        // 护盾风格只在该实体当前仍有护盾时生效；护盾破碎后自动回落到
        // 勇者/觉醒/强化/普通中与该实体身份对应的等级牌。
        boolean shield = entity instanceof ShieldedMob shieldedMob && !shieldedMob.isOverheal() && !shieldedMob.isShieldBroken();
        boolean boosted = HealthBarOverrides.isBoosted(entity)
                || (entity instanceof ClashMob clashMob && clashMob.boosted());
        List<HealthBarBadgeStyle> styles = HealthBarStyleManager.badgeStyles();

        // 每个候选只看一次，英雄/觉醒的识别优先于短时强化。资源包可提供精确组合。
        HealthBarBadgeStyle exact = find(styles, tower, hero, evolved, shield, boosted);
        if (exact != null) return exact;
        if (hero || evolved) {
            HealthBarBadgeStyle special = find(styles, tower, hero, !hero && evolved, shield, false);
            if (special == null) special = find(styles, tower, hero, !hero && evolved, false, false);
            if (special != null) return special;
        }
        HealthBarBadgeStyle plain = find(styles, tower, false, false, shield, false);
        if (plain == null) plain = find(styles, false, false, false, false, false);
        return plain != null ? plain : HealthBarBadgeStyle.DEFAULT;
    }

    private static HealthBarBadgeStyle find(List<HealthBarBadgeStyle> styles, boolean tower, boolean hero,
                                            boolean evolved, boolean shield, boolean boosted) {
        for (HealthBarBadgeStyle style : styles) {
            if (style.matches(tower, hero, evolved, shield, boosted)) {
                return style;
            }
        }
        return null;
    }

    // 英雄默认用长血槽。显式资源包覆写比这条规则优先。
    private static boolean isHero(Entity entity) {
        return CRLeveled.mode(entity) == LevelMode.HERO || entity instanceof ClashMob mob && mob.heroic();
    }

    public static boolean isEvolved(Entity entity) {
        return CRLeveled.mode(entity) == LevelMode.EVOLVED || entity instanceof ClashMob clashMob && clashMob.evolved();
    }

    /** 目前只有真正的防御塔使用塔样式；Wall 等建筑仍走普通血条。 */
    public static boolean isTower(Entity entity) {
        return entity instanceof CrownTower || entity instanceof KingTower;
    }
}
