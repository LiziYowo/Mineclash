package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.entity.building.CrownTower;
import org.liziyowo.mineclash.entity.building.KingTower;
import org.liziyowo.mineclash.entity.mob.ClashMob;

import java.util.List;

/**
 * 按实体上下文选择样式。当前规则：塔专用样式 > 生命值档位样式；护盾样式先取优先级最高项。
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
        boolean evolved = isEvolved(entity);
        if (evolved) {
            for (HealthBarStyle style : styles) {
                if (!style.tower() && style.evolved() && style.minMaxHealth() <= maxHealth) {
                    return style;
                }
            }
        }
        for (HealthBarStyle style : styles) {
            if (!style.tower() && !style.evolved() && style.minMaxHealth() <= maxHealth) {
                return style;
            }
        }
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
        if (isEvolved(entity)) {
            for (ShieldBarStyle style : styles) {
                if (style.evolved()) {
                    return style;
                }
            }
        }
        for (ShieldBarStyle style : styles) {
            if (!style.evolved()) {
                return style;
            }
        }
        return styles.isEmpty() ? ShieldBarStyle.DEFAULT : styles.get(0);
    }

    public static boolean isEvolved(Entity entity) {
        return entity instanceof ClashMob clashMob && clashMob.evolved();
    }

    /** 目前只有真正的防御塔使用塔样式；Wall 等建筑仍走普通血条。 */
    public static boolean isTower(Entity entity) {
        return entity instanceof CrownTower || entity instanceof KingTower;
    }
}
