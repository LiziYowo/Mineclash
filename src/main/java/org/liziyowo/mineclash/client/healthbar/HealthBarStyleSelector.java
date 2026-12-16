package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.building.CrownTower;
import org.liziyowo.mineclash.entity.building.KingTower;

import java.util.List;

/**
 * 按实体上下文选择样式。当前规则：塔专用样式 > 生命值档位样式；护盾样式先取优先级最高项。
 */
public final class HealthBarStyleSelector {

    private HealthBarStyleSelector() {
    }

    public static HealthBarStyle barStyle(LivingEntity entity) {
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
        List<ShieldBarStyle> styles = HealthBarStyleManager.shieldStyles();
        return styles.isEmpty() ? ShieldBarStyle.DEFAULT : styles.get(0);
    }

    /** 目前只有真正的防御塔使用塔样式；Wall 等建筑仍走普通血条。 */
    public static boolean isTower(Entity entity) {
        return entity instanceof CrownTower || entity instanceof KingTower;
    }
}
