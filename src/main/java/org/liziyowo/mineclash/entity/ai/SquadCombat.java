package org.liziyowo.mineclash.entity.ai;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;

/** 一次命中可以通知队长。目标选择和寻路仍由各自的 AI 负责。 */
public final class SquadCombat {
    private SquadCombat() {}

    public static void onHit(SkeletonServant soldier, LivingEntity victim) {
        if (!(soldier.level() instanceof ServerLevel) || !victim.isAlive() || !soldier.hasOwner()) return;
        if (soldier.getOwner() instanceof Mob captain && canThink(captain) && !hasTarget(captain)
                && captain.closerThan(victim, SummonOrders.KEEP_RANGE) && SummonOrders.legal(captain, victim)) {
            captain.setTarget(victim);
        }
        if (!(victim instanceof Mob foe) || !canThink(foe) || hasTarget(foe)) return;
        if (!(foe instanceof Enemy || foe instanceof IronGolem || foe instanceof ClashMob || foe instanceof RangedAttackMob)) return;
        // 只允许反击同队的实体队员。幽灵挥剑不会抢走其他仍然有效的目标。
        respond(foe, soldier);
    }

    private static boolean canThink(Mob mob) { return mob.isAlive() && !mob.isNoAi(); }

    private static boolean hasTarget(Mob mob) {
        if (SummonOrders.legal(mob, mob.getTarget())) return true;
        var brain = mob.getBrain();
        return brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && SummonOrders.legal(mob, brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null));
    }

    private static void respond(Mob mob, SkeletonServant soldier) {
        if (!soldier.hasOwner()) return;
        LivingEntity next = WitchTargeting.nearest(mob, soldier.getOwnerUUID(), null);
        if (next == null) return;
        if (mob instanceof Warden warden) {
            // 只写大脑里的攻击目标会在下一轮被原版清掉，还需同步对应嫌疑人的愤怒。
            if (!warden.canTargetEntity(next) || warden.hasPose(Pose.DIGGING) || warden.hasPose(Pose.EMERGING)) return;
            int missing = AngerLevel.ANGRY.getMinimumAnger() + 20 - warden.getAngerManagement().getActiveAnger(next);
            if (missing > 0) warden.increaseAngerAt(next, missing, false);
            warden.setAttackTarget(next);
        } else if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, next);
        } else mob.setTarget(next);
    }

    /** 仅在实转虚的那一刻清除旧锁定，不在每帧遍历世界。 */
    public static void onConversion(SkeletonServant soldier) {
        if (!(soldier.level() instanceof ServerLevel world)) return;
        for (Mob foe : world.getEntitiesOfClass(Mob.class, soldier.getBoundingBox().inflate(64))) {
            if (foe == soldier) continue;
            var brain = foe.getBrain();
            boolean current = foe.getTarget() == soldier;
            boolean remembered = brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                    && brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == soldier;
            if (foe instanceof Warden warden) {
                warden.clearAnger(soldier);
                if (brain.getMemory(MemoryModuleType.ROAR_TARGET).orElse(null) == soldier)
                    brain.eraseMemory(MemoryModuleType.ROAR_TARGET);
            }
            if (current) foe.setTarget(null);
            if (remembered) brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            if (brain.hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY)
                    && brain.getMemory(MemoryModuleType.HURT_BY_ENTITY).orElse(null) == soldier) {
                brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
            }
            if (foe.getLastHurtByMob() == soldier) foe.setLastHurtByMob(null);
            if ((current || remembered) && canThink(foe) && !hasTarget(foe)) respond(foe, soldier);
        }
    }
}
