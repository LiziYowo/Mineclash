package org.liziyowo.mineclash;

import net.minecraft.world.entity.Entity;
import org.liziyowo.mineclash.api.LevelMode;
import org.jetbrains.annotations.Nullable;
import java.util.UUID;
import org.liziyowo.mineclash.api.LevelScale;

public interface CRLeveled {

    int MIN_LEVEL = LevelScale.MIN;

    int MAX_LEVEL = LevelScale.MAX;

    /** 全模组统一的等级成长倍率。 */
    double LEVEL_GROWTH = 1.1d;

    int crLevel();

    void setCrLevel(int level);

    // 非生物投射物等原有实现仍可沿用原生模式。
    default LevelMode crMode() { return LevelMode.NATIVE; }

    default void setCrMode(LevelMode mode) {}

    // 玩家与直接召唤者分别记录。骷髅认女巫为队长，也能认出打出此牌的玩家。
    default @Nullable UUID crController() { return null; }
    default void setCrController(@Nullable UUID id) {}

    static @Nullable UUID controller(Entity entity) {
        return entity instanceof CRLeveled leveled ? leveled.crController() : null;
    }

    default double crLevelMultiplier() {
        return crMode().multiplier(crLevel());
    }

    static LevelMode mode(Entity entity) {
        return entity instanceof CRLeveled leveled ? leveled.crMode() : LevelMode.NATIVE;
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
