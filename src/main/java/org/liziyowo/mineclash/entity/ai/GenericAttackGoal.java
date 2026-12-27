package org.liziyowo.mineclash.entity.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import org.liziyowo.mineclash.util.TargetUtils;

import java.util.EnumSet;
import java.util.function.DoubleSupplier;

import static org.liziyowo.mineclash.util.TargetUtils.isInRange;
import static org.liziyowo.mineclash.util.TargetUtils.isWithinDistance;

public class GenericAttackGoal<T extends Mob> extends Goal {
    protected boolean isRunning = false;

    protected final T mob;
    protected LivingEntity currentTarget;

    protected double attackRange;
    protected DoubleSupplier attackRangeSupplier;
    protected double verticalHalfHeight;
    protected DoubleSupplier verticalHalfHeightSupplier;
    /** 旧构造方式：保留原始 AABB 外扩判定，不参与地面/空中规则。 */
    protected final boolean legacyRange;
    protected final int windupTicks;
    protected final int postAttackTicks;
    protected final int cooldownTicksMax;

    protected double moveSpeedModifier;


    protected int stateTicks;
    protected int cooldownTicks;

    protected AttackState attackState = AttackState.IDLE;

    protected static final int MAX_LOST_TARGET_TICKS = 4;
    protected int lostTargetTicks;
    private int nextPathTick;

    /** 授权战斗后可继续追猎的最大距离（格）：超出即退出，避免无限追一个逃跑的敌人。 */
    public static final double MAX_CHASE_RANGE = 32.0D;

    public GenericAttackGoal(
            T mob,
            double attackRange,
            int windupTicks,
            int postAttackTicks,
            int cooldownTicks,
            double moveSpeedModifier
    ) {
        this(mob, attackRange, 0.0D, windupTicks, postAttackTicks, cooldownTicks, moveSpeedModifier, true);
    }

    /**
     * 使用圆柱范围判定。
     *
     * @param verticalHalfHeight 圆柱的竖直半高；近战和不可对空远程取 {@code 高度 * 0.75}，
     *                           可对空远程取攻击距离
     */
    public GenericAttackGoal(
            T mob,
            double attackRange,
            double verticalHalfHeight,
            int windupTicks,
            int postAttackTicks,
            int cooldownTicks,
            double moveSpeedModifier
    ) {
        this(mob, attackRange, verticalHalfHeight, windupTicks, postAttackTicks, cooldownTicks, moveSpeedModifier, false);
    }

    private GenericAttackGoal(
            T mob,
            double attackRange,
            double verticalHalfHeight,
            int windupTicks,
            int postAttackTicks,
            int cooldownTicks,
            double moveSpeedModifier,
            boolean legacyRange
    ) {
        this.mob = mob;
        this.attackRange = attackRange;
        this.verticalHalfHeight = verticalHalfHeight;
        this.legacyRange = legacyRange;
        this.windupTicks = windupTicks;
        this.postAttackTicks = postAttackTicks;
        this.cooldownTicksMax = cooldownTicks;
        this.moveSpeedModifier = moveSpeedModifier;

        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /**
     * 攻击距离由供应商每 tick 读取（例如绑定 {@code player.entity_interaction_range} 属性）。
     */
    public GenericAttackGoal(T mob, DoubleSupplier attackRangeSupplier, int windupTicks,
                             int postAttackTicks, int cooldownTicks, double moveSpeedModifier) {
        this(mob, attackRangeSupplier.getAsDouble(), 0.0D, windupTicks, postAttackTicks, cooldownTicks,
                moveSpeedModifier, true);
        this.attackRangeSupplier = attackRangeSupplier;
    }

    /**
     * 攻击距离与圆柱竖直半高都由供应商每 tick 读取。
     */
    public GenericAttackGoal(T mob, DoubleSupplier attackRangeSupplier,
                             DoubleSupplier verticalHalfHeightSupplier,
                             int windupTicks, int postAttackTicks, int cooldownTicks,
                             double moveSpeedModifier) {
        this(mob, attackRangeSupplier.getAsDouble(), verticalHalfHeightSupplier.getAsDouble(),
                windupTicks, postAttackTicks, cooldownTicks, moveSpeedModifier, false);
        this.attackRangeSupplier = attackRangeSupplier;
        this.verticalHalfHeightSupplier = verticalHalfHeightSupplier;
    }

    public enum AttackState {
        IDLE,
        PRE_ATTACK,
        POST_ATTACK
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        // 授权战斗的最大距离：超出则不主动开战 / 继续追猎，避免无限追一个逃跑的敌人
        return SummonOrders.legal(mob, target)
                && isWithinDistance(mob, target, MAX_CHASE_RANGE)
                && isTargetReachable(target);
    }

    @Override
    public boolean canContinueToUse() {
        if (isPostAttack()) return true;
        if (canUse()) {
            lostTargetTicks = 0;
            return true;
        }
        // 目标短暂丢失（切换/出视野）时容忍几 tick，避免频繁 stop/start 打断移动
        if (lostTargetTicks < MAX_LOST_TARGET_TICKS) {
            lostTargetTicks++;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        isRunning = true;
        nextPathTick = 0;
        lostTargetTicks = 0;
        resetState();
    }

    @Override
    public void stop() {
        if (isPreparing()) onWindupCancelled();
        isRunning = false;
        lostTargetTicks = 0;
        resetState();
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.attackRangeSupplier != null) {
            this.attackRange = this.attackRangeSupplier.getAsDouble();
        }
        if (this.verticalHalfHeightSupplier != null) {
            this.verticalHalfHeight = this.verticalHalfHeightSupplier.getAsDouble();
        }

        LivingEntity target = mob.getTarget();
        // 攻击前摇锁定具体目标。死亡、转阵营、虚化或改目标都必须先清空旧动作。
        boolean valid = SummonOrders.legal(mob, target) && isWithinDistance(mob, target, MAX_CHASE_RANGE);
        if (isPreparing() && (target != currentTarget || !valid)) cancelWindup();
        if (!valid) {
            if (isPostAttack()) handlePostAttack();
            return;
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        switch (attackState) {
            case IDLE -> handleIdle(target);
            case PRE_ATTACK -> {
                // 站定攻击前强制转向目标（LookControl 只转头，移动中头部还被钳制在身体 ±75°）
                if (currentTarget != null) {
                    faceTarget(currentTarget);
                    handleWindup(currentTarget);
                }
            }
            case POST_ATTACK -> {
                if (currentTarget != null) {
                    faceTarget(currentTarget);
                }
                handlePostAttack();
            }
        }
    }

    protected void faceTarget(LivingEntity target) {
        double d0 = target.getX() - mob.getX();
        double d2 = target.getZ() - mob.getZ();
        float yaw = (float) (Mth.atan2(d2, d0) * (180.0F / (float) Math.PI)) - 90.0F;
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
    }

    // ===================== 状态处理 =====================

    protected void handleIdle(LivingEntity target) {
        if (cooldownTicks > 0) cooldownTicks--;
        boolean ready = inReach(target);
        if (ready) {
            mob.getNavigation().stop();
            if (!isCooldown()) {
                attackState = AttackState.PRE_ATTACK;
                currentTarget = target;
                stateTicks = 0;
            }
        } else if (mob.tickCount >= nextPathTick && !isNavigatingTo(target)) {
            // 较远的不可达目标不应让一整队士兵每刻重复建路。
            nextPathTick = mob.tickCount + 5 + Math.floorMod(mob.getId(), 3);
            Path path = mob.getNavigation().createPath(target, 0);
            if (path == null || !mob.getNavigation().moveTo(path, moveSpeedModifier)) {
                mob.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), moveSpeedModifier);
            }
        }
    }

    protected boolean inReach(LivingEntity target) {
        return isInAttackRange(target) && mob.hasLineOfSight(target);
    }

    /** 导航当前是否已在朝向目标行进（路径未走完且终点接近目标当前位置） */
    protected boolean isNavigatingTo(LivingEntity target) {
        Path path = mob.getNavigation().getPath();
        return path != null && !path.isDone()
                && path.getTarget() != null
                && path.getTarget().closerThan(target.blockPosition(), 2.0D);
    }

    protected void handleWindup(LivingEntity target) {
        if (stateTicks++ == 0){
            onAttackStart();
        }
        mob.getNavigation().stop();
        if (stateTicks >= windupTicks) {
            if (canPerformAttack(target)){
                performAttack(target);
                attackState = AttackState.POST_ATTACK;
            } else {
                cancelWindup();
            }
            stateTicks = 0;
        }
    }


    protected void handlePostAttack() {
        // 后摇期间保持站定，防止残留导航路径干扰朝向/转身（B-3）
        mob.getNavigation().stop();
        if (++stateTicks >= postAttackTicks) {
            stateTicks = 0;
            cooldownTicks = cooldownTicksMax;
            currentTarget = null;
            attackState = AttackState.IDLE;
        }
    }

    protected boolean canPerformAttack(LivingEntity entity) {
        return SummonOrders.legal(mob, entity) && inReach(entity);
    }

    /** 攻击范围判定；旧构造方式保持原始 AABB 判定。 */
    protected boolean isInAttackRange(LivingEntity target) {
        if (legacyRange) {
            return isInRange(mob, target, attackRange);
        }
        return TargetUtils.isInAttackRange(mob, target, attackRange, verticalHalfHeight);
    }

    /** 目标在竖直方向上是否仍可能被本次攻击命中。 */
    protected boolean isTargetReachable(LivingEntity target) {
        if (legacyRange) {
            return true;
        }
        return TargetUtils.isTargetReachableInHeight(mob, target, verticalHalfHeight);
    }

    public double verticalHalfHeight() {
        return this.verticalHalfHeight;
    }

    public boolean usesLegacyRange() {
        return this.legacyRange;
    }

    private void cancelWindup() {
        onWindupCancelled();
        attackState = AttackState.IDLE;
        stateTicks = 0;
        currentTarget = null;
    }

    /** 子类只负责清除自己的表现，如女巫手上的蓄力球。 */
    protected void onWindupCancelled() {}

    // ===================== 实际攻击 =====================

    protected void performAttack(LivingEntity target) {

    }

    // ===================== 工具方法 =====================

    protected void resetState() {
        attackState = AttackState.IDLE;
        currentTarget = null;
        stateTicks = 0;
        cooldownTicks = 0;
    }

    public void onAttackStart(){mob.swing(InteractionHand.MAIN_HAND);}

    public boolean isIdle() {
        return attackState == AttackState.IDLE;
    }

    public boolean isPreparing(){
        return attackState == AttackState.PRE_ATTACK;
    }

    public boolean isPostAttack() {
        return attackState == AttackState.POST_ATTACK;
    }

    public boolean isAttacking() {
        return isPreparing() || isPostAttack();
    }

    public boolean isCooldown(){
        return cooldownTicks > 0;
    }

    public AttackState getAttackState() {
        return attackState;
    }

    public void setMoveSpeedModifier(double speed){
        this.moveSpeedModifier = speed;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
