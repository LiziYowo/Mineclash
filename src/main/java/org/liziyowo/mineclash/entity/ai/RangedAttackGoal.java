package org.liziyowo.mineclash.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * 远程射程按两实体中心的水平距离计算。11 格正前方与 11 格斜前方的边界一致。
 * 前摇开始和发射共用 inReach，目标离开范围后会取消本次发射。近战仍沿用碰撞箱判断。
 */
public class RangedAttackGoal<T extends Mob> extends GenericAttackGoal<T> {
    public RangedAttackGoal(T mob, double range, int windup, int recovery, int cooldown, double speed) {
        super(mob, range, windup, recovery, cooldown, speed);
    }

    @Override
    protected boolean inReach(LivingEntity target) {
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        return dx * dx + dz * dz <= attackRange * attackRange
                && Math.abs(target.getY() - mob.getY()) <= 6
                && mob.hasLineOfSight(target);
    }
}
