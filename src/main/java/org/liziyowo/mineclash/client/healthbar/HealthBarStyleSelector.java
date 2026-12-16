package org.liziyowo.mineclash.client.healthbar;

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
        for (HealthBarStyle style : styles) {
            if (!style.tower() && style.minMaxHealth() <= maxHealth) {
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
        boolean hero = entity instanceof ClashMob clashMob && clashMob.heroic();
        boolean evolved = isEvolved(entity);
        // 护盾风格只在该实体当前仍有护盾时生效；护盾破碎后自动回落到
        // 勇者/觉醒/强化/普通中与该实体身份对应的等级牌。
        boolean shield = entity instanceof ShieldedMob shieldedMob && !shieldedMob.isShieldBroken();
        boolean boosted = HealthBarOverrides.isBoosted(entity)
                || (entity instanceof ClashMob clashMob && clashMob.boosted());
        List<HealthBarBadgeStyle> styles = HealthBarStyleManager.badgeStyles();

        // 被技能升级的非护盾单位优先使用强化等级牌（覆盖勇者/觉醒外观）。
        if (boosted && !tower && !shield) {
            HealthBarBadgeStyle boostedStyle = find(styles, false, false, false, false, true);
            if (boostedStyle != null) {
                return boostedStyle;
            }
        }
        HealthBarBadgeStyle style = find(styles, tower, hero, evolved, shield, boosted);
        if (style != null) {
            return style;
        }
        if (boosted) {
            style = find(styles, tower, hero, evolved, shield, false);
            if (style != null) {
                return style;
            }
        }
        if (hero && shield) {
            style = find(styles, tower, true, false, false, false);
            if (style != null) {
                return style;
            }
            style = find(styles, tower, false, false, true, false);
            if (style != null) {
                return style;
            }
        }
        if (evolved && shield) {
            style = find(styles, tower, false, true, false, false);
            if (style != null) {
                return style;
            }
            style = find(styles, tower, false, false, true, false);
            if (style != null) {
                return style;
            }
        }
        style = find(styles, tower, false, false, false, false);
        if (style != null) {
            return style;
        }
        style = find(styles, false, false, false, false, false);
        if (style != null) {
            return style;
        }
        return styles.isEmpty() ? HealthBarBadgeStyle.DEFAULT : styles.get(0);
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

    public static boolean isEvolved(Entity entity) {
        return entity instanceof ClashMob clashMob && clashMob.evolved();
    }

    /** 目前只有真正的防御塔使用塔样式；Wall 等建筑仍走普通血条。 */
    public static boolean isTower(Entity entity) {
        return entity instanceof CrownTower || entity instanceof KingTower;
    }
}
