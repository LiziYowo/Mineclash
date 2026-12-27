package org.liziyowo.mineclash.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.function.DoubleSupplier;

/**
 * 远程攻击 Goal。射程、竖直范围与视线判定统一由 {@link GenericAttackGoal} 提供：
 * 射程来自实体属性（通常是 {@code player.entity_interaction_range}），
 * 目标必须在圆柱射程内、满足地面/空中高度规则并且可见。
 * 前摇开始和发射共用同一套判定，目标离开范围后会取消本次发射。
 */
public class RangedAttackGoal<T extends Mob> extends GenericAttackGoal<T> {
    public RangedAttackGoal(T mob, double range, int windup, int recovery, int cooldown, double speed) {
        super(mob, range, windup, recovery, cooldown, speed);
    }

    public RangedAttackGoal(T mob, DoubleSupplier range, int windup, int recovery, int cooldown, double speed) {
        super(mob, range, windup, recovery, cooldown, speed);
    }

    public RangedAttackGoal(T mob, DoubleSupplier range, DoubleSupplier verticalHalfHeight,
                            int windup, int recovery, int cooldown, double speed) {
        super(mob, range, verticalHalfHeight, windup, recovery, cooldown, speed);
    }

    @Override
    protected boolean inReach(LivingEntity target) {
        return super.inReach(target);
    }
}
