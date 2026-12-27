package org.liziyowo.mineclash.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;

import java.util.EnumSet;

/**
 * 召唤物空闲归位 / 队形（照搬 royale-spells {@code FollowSummonerGoal}）：带 MOVE 标志的正式 Goal，
 * <b>只在没有战斗目标时运行</b>，优先级低于攻击 Goal。
 * 目标选择归 {@link SummonOrders}，本 Goal 只负责寻路——两者职责分离，不再抢同一套导航。
 *
 * <p>开始 / 结束距离不同（滞回）避免在边缘反复启停抖动；空闲时站到母体朝向前方 2.5 格、
 * 按稳定槽位左右错开；每 10 tick 重寻路。不做传送、不免碰撞。</p>
 */
public class FollowSummonerGoal extends Goal {
    /** 重寻路间隔（tick）。 */
    private static final int REPATH_INTERVAL = 10;
    /** 空闲队形：站在母体朝向前方多远（格）。 */
    private static final double FORMATION_FORWARD = 2.5D;
    /** 相邻槽位的横向间距（格）。 */
    private static final double FORMATION_SPACING = 0.9D;
    /** 到位判定距离平方。 */
    private static final double ARRIVED_SQ = 1.0D;
    /** 接战判定距离（与 {@link GenericAttackGoal#MAX_CHASE_RANGE} 一致）及其平方。 */
    private static final double ENGAGE_RANGE = GenericAttackGoal.MAX_CHASE_RANGE;
    private static final double ENGAGE_RANGE_SQ = ENGAGE_RANGE * ENGAGE_RANGE;

    private final SkeletonServant mob;
    private final double startDistance;
    private final double stopDistance;
    private final double speedModifier;

    private @Nullable LivingEntity mother;
    private int repathCooldown;

    public FollowSummonerGoal(SkeletonServant mob, double startDistance, double stopDistance, double speedModifier) {
        this.mob = mob;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        this.speedModifier = speedModifier;
        // 只用 MOVE：LOOK 让 LookControl 直接驱动，避免与 LookAtPlayerGoal 抢 LOOK 标志而被阻塞
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    private @Nullable LivingEntity resolveMother() {
        var owner = mob.getOwner();
        return owner instanceof LivingEntity living && living.isAlive() && SquadRelations.sameSide(mob, living) ? living : null;
    }

    /**
     * 是否正处于“可接战”状态：有目标且在授权追猎距离内。
     * 目标为 null 或远超追猎距离（例如被 32 格外的远程打了一下）都算空闲——否则会既不攻击也不归位。
     */
    private boolean hasCombat() {
        LivingEntity target = mob.getTarget();
        return target != null && mob.canTargetByState(target)
                && mob.distanceToSqr(target) <= ENGAGE_RANGE_SQ;
    }

    @Override
    public boolean canUse() {
        if (hasCombat()) {
            return false; // 有战斗目标时不运行
        }
        mother = resolveMother();
        return mother != null && mob.distanceTo(mother) > startDistance;
    }

    @Override
    public boolean canContinueToUse() {
        if (mother == null || !mother.isAlive() || !SquadRelations.sameSide(mob, mother) || hasCombat()) {
            return false; // 进入战斗立即退出，交给攻击 Goal 主动压近
        }
        return mob.distanceTo(mother) > stopDistance;
    }

    @Override
    public void start() {
        repathCooldown = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        mother = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (mother == null) {
            return;
        }
        if (repathCooldown-- > 0) {
            return;
        }
        repathCooldown = REPATH_INTERVAL;

        Vec3 anchor = formationAnchor(mother);
        if (mob.distanceToSqr(anchor) < ARRIVED_SQ) {
            mob.getNavigation().stop();
            return;
        }
        Path path = mob.getNavigation().createPath(BlockPos.containing(anchor), 0);
        if (path == null || !mob.getNavigation().moveTo(path, speedModifier)) {
            mob.getNavigation().moveTo(anchor.x, anchor.y, anchor.z, speedModifier);
        }
        mob.getLookControl().setLookAt(anchor.x, anchor.y, anchor.z, 30.0F, 30.0F);
    }

    /** 空闲队形：母体朝向前方 {@link #FORMATION_FORWARD} 格，按稳定槽位左右错开。 */
    private Vec3 formationAnchor(LivingEntity mother) {
        Vec3 view = mother.getViewVector(1.0F);
        Vec3 forward = new Vec3(view.x, 0.0D, view.z);
        if (forward.lengthSqr() < 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        forward = forward.normalize();
        Vec3 left = new Vec3(forward.z, 0.0D, -forward.x);
        return mother.position().add(forward.scale(FORMATION_FORWARD)).add(left.scale(slotOffset()));
    }

    /** 用 UUID 派生稳定槽位，避免每次重寻路都换位置导致来回横跳。 */
    private double slotOffset() {
        int slot = Math.floorMod(mob.getUUID().hashCode(), 3) - 1;
        return slot * FORMATION_SPACING;
    }
}
