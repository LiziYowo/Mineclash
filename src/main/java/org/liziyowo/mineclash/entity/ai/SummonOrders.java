package org.liziyowo.mineclash.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;
import org.liziyowo.mineclash.util.TargetUtils;
import org.liziyowo.mineclash.util.TeamUtils;

import java.util.UUID;
import java.util.function.Predicate;

/**
 * 这里只选目标。走位归攻击和跟随 Goal 管理。
 * 每个护卫各存一个观察记录，不用静态表持有实体，也不会串到下一次存档。
 */
public final class SummonOrders {
    public static final int MASTER_SYNC_DELAY = 5;
    public static final double KEEP_RANGE = 24;
    public static final double MOTHER_RANGE = 32;
    private static final int AVENGE_TICKS = 100;

    private SummonOrders() {}

    private static volatile Predicate<LivingEntity> combatants = unit -> false;

    /** Optional provider identity, not permission to attack. The team, state and reach checks still apply. */
    public static void partnerCombatants(Predicate<LivingEntity> test) {
        combatants = java.util.Objects.requireNonNull(test);
    }

    public static final class Watch {
        private UUID target;
        private int confirmedTicks;

        private boolean confirmed(@Nullable LivingEntity next) {
            if (next == null) {
                target = null;
                confirmedTicks = 0;
                return false;
            }
            if (!next.getUUID().equals(target)) {
                target = next.getUUID();
                confirmedTicks = 0;
            }
            if (confirmedTicks < MASTER_SYNC_DELAY) confirmedTicks++;
            return confirmedTicks >= MASTER_SYNC_DELAY;
        }
    }

    public static boolean escort(@Nullable Mob mob) {
        return mob instanceof SkeletonServant servant && servant.hasOwner();
    }

    public static @Nullable LivingEntity select(SkeletonServant servant) {
        return select(servant, servant.getOwner());
    }

    public static @Nullable LivingEntity select(SkeletonServant servant, @Nullable LivingEntity master) {
        if (servant.level().isClientSide) return servant.getTarget();
        if (master != null && !SquadRelations.sameSide(servant, master)) master = null;
        LivingEntity designated = master instanceof Mob mob && mob.isAlive() ? mob.getTarget() : null;
        boolean confirmed = servant.watch().confirmed(designated);
        LivingEntity own = servant.getTarget();
        if (valid(servant, own, KEEP_RANGE)) return own;
        if (master != null && master.tickCount - master.getLastHurtByMobTimestamp() <= AVENGE_TICKS) {
            LivingEntity attacker = master.getLastHurtByMob();
            if (valid(servant, attacker, KEEP_RANGE)) return attacker;
        }
        return confirmed && valid(servant, designated, MOTHER_RANGE) ? designated : null;
    }

    private static boolean valid(SkeletonServant servant, @Nullable LivingEntity candidate, double range) {
        return candidate != null && servant.distanceToSqr(candidate) <= range * range && legal(servant, candidate);
    }

    /** 生成类别只描述自然刷怪。另一模组的战斗单位也能是 CREATURE。
     * 这里只处理已经发生的交战或队长命令，绝不扫描和平生物开新战。 */
    public static boolean legal(LivingEntity self, @Nullable LivingEntity candidate) {
        return candidate != null && candidate != self && self.level() == candidate.level()
                && candidate.isAlive() && candidate.isAttackable() && !candidate.isInvulnerable()
                && !candidate.isSpectator() && !TargetUtils.isPlayerInCreativeOrSpectator(candidate)
                && !SquadRelations.shadow(candidate)
                && !self.isAlliedTo(candidate) && !candidate.isAlliedTo(self)
                && !TeamUtils.isInSameTeam(self, candidate)
                && !isPeaceful(candidate)
                && (!(self instanceof ClashMob clashMob) || clashMob.canTargetByState(candidate))
                && self.canAttack(candidate);
    }

    /** Spawn categories alone do not determine whether a summoned troop is a civilian. */
    private static boolean isPeaceful(LivingEntity entity) {
        return switch (entity.getType().getCategory()) {
            case CREATURE, WATER_CREATURE, AMBIENT, WATER_AMBIENT -> !combatants.test(entity);
            default -> false;
        };
    }
}
