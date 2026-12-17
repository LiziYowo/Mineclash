package org.liziyowo.mineclash;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;

public interface CRLeveled {

    int MIN_LEVEL = 1;

    int MAX_LEVEL = 99;

    /** 全模组统一的等级成长倍率。 */
    double LEVEL_GROWTH = 1.1d;

    int crLevel();

    void setCrLevel(int level);

    default double crLevelMultiplier() {
        return Math.pow(LEVEL_GROWTH, crLevel() - 1);
    }

    static int of(Entity entity) {
        return entity instanceof CRLeveled leveled ? leveled.crLevel() : MIN_LEVEL;
    }

    static void set(Entity entity, int level) {
        if (entity instanceof CRLeveled leveled) {
            leveled.setCrLevel(level);
        }
    }

    static double multiplier(Entity entity) {
        return entity instanceof CRLeveled leveled ? leveled.crLevelMultiplier() : 1.0D;
    }
}
