package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.unit.ClashUnit;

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

        float maxHealth = entity.getMaxHealth();
        for (HealthBarStyle style : styles) {
            if (style.entityMatch().matches(entity)
                    && style.minMaxHealth() <= maxHealth) {
                return style;
            }
        }
        for (HealthBarStyle style : styles) {
            if (style.entityMatch().matches(entity)) {
                return style;
            }
        }
        return HealthBarStyle.DEFAULT;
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
        for (ShieldBarStyle style : styles) {
            if (style.entityMatch().matches(entity)) {
                return style;
            }
        }
        return ShieldBarStyle.DEFAULT;
    }

    public static HealthBarBadgeStyle badgeStyle(LivingEntity entity) {
        ResourceLocation overrideId = HealthBarOverrides.getBadgeStyleOverride(entity);
        if (overrideId != null) {
            HealthBarBadgeStyle override = HealthBarStyleManager.badgeStyle(overrideId);
            if (override != null) {
                return override;
            }
        }
        ClashUnit unit = ClashUnit.of(entity);
        boolean hero = unit != null && unit.heroic();
        boolean evolved = isEvolved(entity);
        // 护盾风格只在该实体当前仍有护盾时生效；护盾破碎后自动回落到
        // 勇者/觉醒/护盾/普通中与该实体身份对应的等级牌。
        boolean shield = false;
        for (HealthLayer layer : HealthLayers.layers(entity)) {
            if (layer.hud().shieldStyle() && layer.isUsable()) {
                shield = true;
                break;
            }
        }
        List<HealthBarBadgeStyle> styles = HealthBarStyleManager.badgeStyles();

        HealthBarBadgeStyle style = find(styles, entity, hero, evolved, shield);
        if (style != null) {
            return style;
        }
        if (hero && shield) {
            style = find(styles, entity, true, false, false);
            if (style != null) {
                return style;
            }
            style = find(styles, entity, false, false, true);
            if (style != null) {
                return style;
            }
        }
        if (evolved && shield) {
            style = find(styles, entity, false, true, false);
            if (style != null) {
                return style;
            }
            style = find(styles, entity, false, false, true);
            if (style != null) {
                return style;
            }
        }
        style = find(styles, entity, false, false, false);
        if (style != null) {
            return style;
        }
        for (HealthBarBadgeStyle candidate : styles) {
            if (candidate.entityMatch().matches(entity)) {
                return candidate;
            }
        }
        return HealthBarBadgeStyle.DEFAULT;
    }

    private static HealthBarBadgeStyle find(List<HealthBarBadgeStyle> styles, LivingEntity entity,
                                            boolean hero, boolean evolved, boolean shield) {
        for (HealthBarBadgeStyle style : styles) {
            if (style.matches(hero, evolved, shield) && style.entityMatch().matches(entity)) {
                return style;
            }
        }
        return null;
    }

    public static boolean isEvolved(Entity entity) {
        ClashUnit unit = ClashUnit.of(entity);
        return unit != null && unit.evolved();
    }

    public static boolean isBoosted(LivingEntity entity) {
        ClashUnit unit = ClashUnit.of(entity);
        return HealthBarOverrides.isBoosted(entity)
                || (unit != null && unit.boosted());
    }

}
