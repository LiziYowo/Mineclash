package org.liziyowo.mineclash.entity.ai;

import org.liziyowo.mineclash.util.TargetUtils;
import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.ClashWitch;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;

import java.util.UUID;

/**
 * 敌方索敌仲裁（照搬 royale-spells Beta 5 {@code WitchTargeting} 的职责边界，选择规则按项目需求调整）：
 * 只仲裁<b>已经与女巫小队交战</b>的单位，不是全世界强制搜敌，
 * 也不改变女巫的逃跑 / 走路 / 攻击间隔 / 射程 / 弹体，女巫自身的攻击目标也不被强改。
 *
 * <p>规则（不再按“近战 / 远程”类型判断——那不可靠）：</p>
 * <ol>
 *   <li><b>最近攻击过女巫</b> → 保持锁定女巫（无论它现在想打谁）；</li>
 *   <li>否则 → 在女巫小队内选一个合法目标（可能就是女巫，也可能是她的骷髅）。</li>
 * </ol>
 *
 * <p>经 {@code LivingChangeTargetEvent} 接入（见 {@code CREntityEvents}）。</p>
 */
public final class WitchTargeting {
    /** “最近攻击过女巫”的认定窗口（tick）。原版只在目标死亡时才清 {@code lastHurtMob}，无时间窗，故自建。 */
    private static final int WITCH_AGGRO_TICKS = 100;
    /** FOLLOW_RANGE 钳制下限 / 上限（格）。 */
    private static final double MIN_RANGE = 4.0D;
    private static final double MAX_RANGE = 48.0D;

    private WitchTargeting() {
    }

    /** 女巫小队成员：女巫本人 + 她的护卫骷髅（含主人已失的孤立护卫）。 */
    public static boolean member(@Nullable LivingEntity entity) {
        return entity instanceof ClashWitch
                || entity instanceof SkeletonServant servant && servant.getOwner() instanceof ClashWitch;
    }

    /** 同一小队：主人 UUID 相同；孤立护卫（主人已失）视为与任意成员同队。 */
    private static boolean sameSquad(LivingEntity a, LivingEntity b) {
        if (a == b) {
            return true;
        }
        if (!(b instanceof ClashWitch) && !(b instanceof SkeletonServant)) {
            return false;
        }
        UUID ownerA = ownerOf(a);
        return ownerA == null || ownerA.equals(ownerOf(b));
    }

    private static @Nullable UUID ownerOf(LivingEntity entity) {
        if (entity instanceof ClashWitch witch) {
            return witch.getUUID();
        }
        if (entity instanceof SkeletonServant servant) {
            net.minecraft.world.entity.Entity owner = servant.getOwner();
            return owner == null ? null : owner.getUUID();
        }
        return null;
    }

    /** 目标合法性（排除友军 / 不可攻击 / 无敌暗影幽灵 / 和平动物）。 */
    public static boolean legal(Mob attacker, @Nullable LivingEntity candidate) {
        if (candidate == null || candidate == attacker || !candidate.isAlive() || !candidate.isAttackable()) {
            return false;
        }
        if (TargetUtils.isPlayerInCreativeOrSpectator(candidate)) {
            return false;
        }
        if (candidate.isAlliedTo(attacker) || TeamUtils.isInSameTeam(attacker, candidate)) {
            return false;
        }
        if (candidate instanceof SkeletonServant servant && servant.isShadow()) {
            return false;
        }
        if (attacker instanceof ClashMob clashMob && !clashMob.canTargetByState(candidate)) {
            return false;
        }
        return attacker.canAttack(candidate);
    }

    private static double range(Mob mob) {
        return Math.max(MIN_RANGE, Math.min(MAX_RANGE, mob.getAttributeValue(Attributes.FOLLOW_RANGE)));
    }

    /** 该生物最近是否攻击过女巫（近战与弹射都会记录 {@code lastHurtMob}）。 */
    private static boolean recentlyHitWitch(Mob mob, LivingEntity victim) {
        return victim instanceof ClashWitch
                && mob.tickCount - mob.getLastHurtMobTimestamp() <= WITCH_AGGRO_TICKS;
    }

    /**
     * 仲裁一个即将被设置的目标。
     *
     * @param mob      正在选目标的生物
     * @param proposed 原生 AI 想要设置的目标（可能为 {@code null}）
     * @return 实际应采用的目标
     */
    public static @Nullable LivingEntity choose(Mob mob, @Nullable LivingEntity proposed) {
        // 女巫自身目标不被强改；无目标可仲裁
        if (mob instanceof ClashWitch || proposed == null) {
            return proposed;
        }

        double limit = range(mob);
        limit *= limit;

        // ① 最近攻击过女巫 → 保持锁定女巫
        LivingEntity lastVictim = mob.getLastHurtMob();
        if (lastVictim != null && recentlyHitWitch(mob, lastVictim)
                && legal(mob, lastVictim) && mob.distanceToSqr(lastVictim) <= limit) {
            return lastVictim;
        }

        // ② 只仲裁“正在跟女巫小队打”的单位；在小队内选合法目标（可能就是女巫）
        if (!member(proposed) || !legal(mob, proposed)) {
            return proposed;
        }
        LivingEntity chosen = proposed;
        double best = mob.distanceToSqr(proposed);
        for (LivingEntity candidate : mob.level().getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(range(mob)),
                e -> member(e) && sameSquad(proposed, e) && legal(mob, e) && mob.hasLineOfSight(e))) {
            double d = mob.distanceToSqr(candidate);
            if (d < best) {
                best = d;
                chosen = candidate;
            }
        }
        return chosen;
    }
}
