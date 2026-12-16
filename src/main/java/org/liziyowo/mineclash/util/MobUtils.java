package org.liziyowo.mineclash.util;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;

/**
 * 生物移动判断与 AI 行为控制工具。
 */
public final class MobUtils {

    private MobUtils() {
    }

    public static boolean isMoving(PathfinderMob entity) {
        return entity.getNavigation().isInProgress() || entity.getDeltaMovement().lengthSqr() >= 0.01;
    }

    /**
     * 中断生物当前的目标、导航与正在运行的目标（用于冻结 / 晕眩）。
     */
    public static void interruptActions(LivingEntity entity) {
        if (entity.level().isClientSide || !(entity instanceof Mob mob)) {
            return;
        }
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setAggressive(false);
        mob.setJumping(false);
        mob.getNavigation().stop();
        stopRunningGoals(mob.goalSelector);
        stopRunningGoals(mob.targetSelector);
    }

    public static void stopRunningGoals(GoalSelector selector) {
        for (WrappedGoal wrappedGoal : selector.getAvailableGoals()) {
            if (wrappedGoal.isRunning()) {
                wrappedGoal.stop();
            }
        }
    }
}
