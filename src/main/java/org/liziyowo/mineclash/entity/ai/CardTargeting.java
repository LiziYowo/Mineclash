package org.liziyowo.mineclash.entity.ai;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.api.HandPartner;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;
import org.liziyowo.mineclash.util.StatusEffectUtils;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Player-deployed troops only. A connected ClashSpell already runs its selector for these mobs.
 * Without it, follow the same order, visibility, retention and retaliation rules on the server.
 * Target selection never moves the mob or expands the attack goal's reach.
 */
public final class CardTargeting {
    static final int SCAN_INTERVAL = 5;
    static final int ACQUIRE = 16;
    static final int SIGHT_GRACE = 60;
    private static final Map<ClashMob, Sight> SIGHTS = new WeakHashMap<>();

    private CardTargeting() {}

    private record Sight(UUID id, long lastSeen) {
        boolean matches(LivingEntity other) { return id.equals(other.getUUID()); }
    }

    public static boolean controlled(Mob unit) {
        return unit instanceof ClashMob && CRLeveled.controller(unit) != null;
    }

    private static boolean delegated() {
        return SummonOrders.partnerLinked() || HandPartner.linked();
    }

    public static void onHit(DamageSource source, LivingEntity victim) {
        if (!delegated() && source.getEntity() instanceof ServerPlayer player)
            CardOrders.record(player, source, victim);
    }

    static boolean pvp(ServerPlayer owner, Player player) {
        return owner != player && !player.isCreative() && !player.isSpectator()
                && owner.serverLevel().getServer().isPvpAllowed() && owner.canHarmPlayer(player);
    }

    static @Nullable ServerPlayer commander(ClashMob unit) {
        UUID id = CRLeveled.controller(unit);
        if (id == null || !(unit.level() instanceof ServerLevel world)) return null;
        ServerPlayer player = world.getServer().getPlayerList().getPlayer(id);
        return player != null && player.isAlive() && !player.isRemoved() && player.level() == world ? player : null;
    }

    /** Same-controller troops can be split by /team. The actual player and owned pets remain safe. */
    public static boolean protectedTarget(ClashMob unit, LivingEntity other) {
        ServerPlayer owner = commander(unit);
        if (owner == null || owner == other) return true;
        if (other instanceof Player player && !pvp(owner, player)) return true;
        if (unit.getTeam() != null && other.getTeam() != null) return unit.getTeam().isAlliedTo(other.getTeam());
        return owner.getUUID().equals(CardOrders.owner(other));
    }

    private static boolean recentAttacker(LivingEntity victim, LivingEntity target) {
        return victim.getLastHurtByMob() == target
                && victim.tickCount - victim.getLastHurtByMobTimestamp() <= CardOrders.DURATION;
    }

    private static boolean permitted(ClashMob unit, ServerPlayer owner, @Nullable CardOrders.Mark order,
                                     @Nullable Sight sight, LivingEntity candidate) {
        if (!SummonOrders.legal(unit, candidate)) return false;
        if (unit instanceof SkeletonServant guard && guard.getOwner() instanceof Mob leader
                && leader.isAlive() && SquadRelations.sameSide(unit, leader)
                && (leader.getTarget() == candidate || recentAttacker(leader, candidate))) return true;
        if (unit.getTeam() != null && candidate.getTeam() != null) return true; // allies already rejected
        if (sight != null && sight.matches(candidate) && candidate instanceof Mob
                && (candidate instanceof Enemy || candidate instanceof RangedAttackMob
                || CardOrders.owner(candidate) != null)) return true;
        if (order != null && (order.focus().equals(candidate.getUUID())
                && unit.distanceToSqr(candidate) <= CardOrders.REACH * CardOrders.REACH || order.covers(candidate)))
            return true;
        if (recentAttacker(unit, candidate) || recentAttacker(owner, candidate)) return true;
        if (candidate instanceof Mob enemy && enemy.getTarget() != null
                && SquadRelations.sameSide(unit, enemy.getTarget())) return true;
        return candidate instanceof Enemy && !(candidate instanceof NeutralMob) && CardOrders.owner(candidate) == null;
    }

    private static @Nullable Sight recent(ClashMob mob) {
        Sight sight = SIGHTS.get(mob);
        if (sight != null && mob.level().getGameTime() - sight.lastSeen() > SIGHT_GRACE) {
            SIGHTS.remove(mob);
            return null;
        }
        return sight;
    }

    private static @Nullable LivingEntity select(ClashMob unit, ServerLevel world, ServerPlayer player, @Nullable Sight sight) {
        CardOrders.Mark order = CardOrders.current(player);
        LivingEntity priority = order == null ? null : order.priority(unit);
        if (priority != null) return priority;
        LivingEntity current = unit.getTarget();
        if (current == null && sight != null && world.getEntity(sight.id()) instanceof LivingEntity seen) current = seen;
        double keep = SummonOrders.KEEP_RANGE * SummonOrders.KEEP_RANGE;
        boolean retain = current != null && unit.distanceToSqr(current) <= keep
                && permitted(unit, player, order, sight, current);
        if (retain && unit.hasLineOfSight(current)) return current;

        LivingEntity attacker = unit.getLastHurtByMob();
        if (attacker != null && recentAttacker(unit, attacker) && unit.distanceToSqr(attacker) <= keep
                && permitted(unit, player, order, sight, attacker) && unit.hasLineOfSight(attacker)) return attacker;

        LivingEntity best = retain && sight != null && sight.matches(current) ? current : null;
        double closest = Double.POSITIVE_INFINITY;
        var bounds = unit.getBoundingBox().inflate(ACQUIRE, 8, ACQUIRE);
        for (LivingEntity next : world.getEntitiesOfClass(LivingEntity.class, bounds)) {
            double d = unit.distanceToSqr(next);
            if (d >= closest || next.position().subtract(unit.position()).horizontalDistanceSqr() > ACQUIRE * ACQUIRE
                    || !permitted(unit, player, order, sight, next) || !unit.hasLineOfSight(next)) continue;
            best = next;
            closest = d;
        }
        return best;
    }

    /** Old hand providers rank before they check vertical reach. Only when such a candidate
     * is actually vetoed do we need to look for another. Current providers filter up front. */
    public static @Nullable LivingEntity afterHeightVeto(ClashMob unit) {
        if (!HandPartner.linked() || SummonOrders.partnerLinked()
                || !(unit.level() instanceof ServerLevel world) || unit.isNoAi()) return null;
        ServerPlayer player = commander(unit);
        return player == null ? null : select(unit, world, player, recent(unit));
    }

    // Like the shared selector, preselect while deploying. MobMixin keeps movement and
    // attacks disabled until the deployment window ends.
    public static void tick(ClashMob unit) {
        if (delegated() || !controlled(unit) || !(unit.level() instanceof ServerLevel world)
                || !unit.isAlive() || unit.isNoAi()
                || StatusEffectUtils.isFrozen(unit) || StatusEffectUtils.isStunned(unit)) return;
        LivingEntity current = unit.getTarget();
        Sight sight = recent(unit);
        if (unit.tickCount % SCAN_INTERVAL != 0 && (current == null ? sight == null : SummonOrders.legal(unit, current))) return;
        ServerPlayer player = commander(unit);
        LivingEntity selected = player == null ? null : select(unit, world, player, sight);
        if (current != selected) unit.setTarget(selected);
        // Another event subscriber can veto or redirect a target. Remember only what was accepted.
        LivingEntity accepted = unit.getTarget();
        if (accepted == null) SIGHTS.remove(unit);
        else if (unit.hasLineOfSight(accepted)) SIGHTS.put(unit, new Sight(accepted.getUUID(), world.getGameTime()));
    }
}
