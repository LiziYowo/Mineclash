package org.liziyowo.mineclash.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.RangedAttackMob;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.ClashWitch;
import org.liziyowo.mineclash.entity.mob.EliteMusketeer;
import org.liziyowo.mineclash.entity.mob.Zappies;

import java.util.UUID;

/** 只在已经交战的小队里选人。保留旧类名，给调用这个工具的附属兼容。 */
public final class WitchTargeting {
    private WitchTargeting() {}

    public static boolean member(@Nullable LivingEntity unit) {
        return SquadRelations.leaderId(unit) != null;
    }

    public static boolean legal(Mob attacker, @Nullable LivingEntity candidate) {
        return SummonOrders.legal(attacker, candidate);
    }

    static double range(Mob mob) {
        return Math.clamp(mob.getAttributeValue(Attributes.FOLLOW_RANGE), 4, 48);
    }

    private static boolean ranged(Mob mob) {
        return mob instanceof RangedAttackMob || mob instanceof ClashWitch || mob instanceof Zappies
                || mob instanceof EliteMusketeer;
    }

    /** 同一队里的远程锁定先看到的活人，近战只检查比当前目标更近的队员。 */
    public static @Nullable LivingEntity choose(Mob mob, @Nullable LivingEntity proposed) {
        if (SquadRelations.shadow(proposed)) return null;
        UUID team = SquadRelations.leaderId(proposed);
        if (team == null || proposed == null) return proposed;
        if (!legal(mob, proposed)) return null;
        if (ranged(mob)) {
            LivingEntity current = mob.getTarget();
            if (current != null && current != proposed && team.equals(SquadRelations.leaderId(current))
                    && legal(mob, current) && mob.closerThan(current, range(mob)) && mob.hasLineOfSight(current)) {
                return current;
            }
            return proposed;
        }
        LivingEntity seed = mob.hasLineOfSight(proposed) ? proposed : null;
        LivingEntity nearest = nearest(mob, team, seed);
        return nearest == null ? proposed : nearest;
    }

    static @Nullable LivingEntity nearest(Mob mob, UUID leader, @Nullable LivingEntity seed) {
        double radius = range(mob);
        double best = Math.min(radius * radius, seed == null ? Double.POSITIVE_INFINITY : mob.distanceToSqr(seed));
        LivingEntity result = seed;
        var box = mob.getBoundingBox().inflate(Math.sqrt(best));
        for (ClashMob member : mob.level().getEntitiesOfClass(ClashMob.class, box,
                other -> other != seed && leader.equals(SquadRelations.leaderId(other)))) {
            double d = mob.distanceToSqr(member);
            if (d <= best && legal(mob, member) && mob.hasLineOfSight(member)) {
                result = member;
                best = d;
            }
        }
        return result;
    }
}
