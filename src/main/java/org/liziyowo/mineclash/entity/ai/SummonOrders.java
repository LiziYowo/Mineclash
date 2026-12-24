package org.liziyowo.mineclash.entity.ai;

import org.liziyowo.mineclash.util.TargetUtils;
import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 骷髅仆从统一目标选择（照搬 royale-spells「女巫卡牌边界与召唤物 AI」中 {@code SummonOrders} 的职责边界）：
 * <b>只选目标，绝不写 Navigation</b>——寻路完全交给 Goal，
 * 以此消除“跟随指令与近战 Goal 抢导航、母体空目标被传播成自身空目标”的问题。
 *
 * <p>优先级（自上而下，取第一个成立的；仅在目标确实变化时才 {@code setTarget}）：</p>
 * <ol>
 *   <li><b>仆从自己的目标优先</b>——已有合法目标就一直打自己的（≤{@link #KEEP_RANGE}，短暂丢视线也继续）；</li>
 *   <li><b>优先反击攻击主人的目标</b>（≤{@link #KEEP_RANGE}）；</li>
 *   <li><b>主人的目标延迟 {@link #MASTER_SYNC_DELAY} tick 再同步</b>给仆从（≤{@link #MOTHER_RANGE}），
 *       给主人一点确认目标的时间，也避免瞬间一拥而上；</li>
 *   <li><b>不主动攻击别人</b>——以上都没有就保持无目标，不会自己去找敌人。</li>
 * </ol>
 *
 * <p>阵营规则优先于距离：不打母体 / 队友 / 自己的暗影军团 / 无敌暗影幽灵 / 和平动物。
 * 本项目暂无“玩家主动攻击指令”系统，参考实现的规则①在此不适用（已省略）。</p>
 */
public final class SummonOrders {
    private SummonOrders() {
    }

    /** 主人目标同步给仆从的延迟（tick）。 */
    public static final int MASTER_SYNC_DELAY = 5;
    /** 仆从自身目标 / 反击的最大距离（格）。 */
    public static final double KEEP_RANGE = 24.0D;
    /** 主人目标同步的最大距离（格）。 */
    public static final double MOTHER_RANGE = 32.0D;
    /** “为主人报仇”只认最近这么久以内挨的打（tick）。 */
    private static final int AVENGE_TICKS = 100;

    /** 每个仆从对“主人当前目标”的观察记录，用于实现延迟同步。 */
    private static final class MasterWatch {
        @Nullable LivingEntity target;
        int ticks;
    }

    private static final Map<SkeletonServant, MasterWatch> WATCH = new WeakHashMap<>();

    /**
     * 是否适用统一护卫逻辑：曾归属某个召唤者（女巫或骷髅将军）。
     * 用“曾有主人”而非“主人当前可解析”——这正是 Beta 5 的孤立护卫分支：
     * 主人已死 / 被移除后，护卫仍继续已获准的目标并还击（UUID 与阵营不清空）。
     */
    public static boolean escort(@Nullable Mob mob) {
        return mob instanceof SkeletonServant servant && servant.hasOwner();
    }

    /** 选出本 tick 应有的目标（{@code null} 表示无目标）。 */
    public static @Nullable LivingEntity select(SkeletonServant servant) {
        if (!(servant.level() instanceof ServerLevel)) {
            return servant.getTarget();
        }

        // ① 仆从自己的目标优先
        LivingEntity own = servant.getTarget();
        if (valid(servant, own, KEEP_RANGE)) {
            return own;
        }

        // ② 优先反击攻击主人的目标
        LivingEntity attacker = masterAttacker(servant);
        if (attacker != null) {
            return attacker;
        }

        // ③ 主人的目标延迟后再同步
        return delayedMasterTarget(servant);
    }

    /** 最近攻击过主人的敌人（主人已死也允许报仇——孤立护卫仍会还击）。 */
    private static @Nullable LivingEntity masterAttacker(SkeletonServant servant) {
        Entity owner = servant.getOwner();
        if (!(owner instanceof LivingEntity master)) {
            return null;
        }
        LivingEntity attacker = master.getLastHurtByMob();
        if (!valid(servant, attacker, KEEP_RANGE)) {
            return null;
        }
        return master.tickCount - master.getLastHurtByMobTimestamp() <= AVENGE_TICKS ? attacker : null;
    }

    /** 主人的目标：连续观察 {@link #MASTER_SYNC_DELAY} tick 后才同步给仆从。 */
    private static @Nullable LivingEntity delayedMasterTarget(SkeletonServant servant) {
        Entity owner = servant.getOwner();
        LivingEntity target = (owner instanceof Mob master && master.isAlive())
                ? master.getTarget()
                : null;
        if (!valid(servant, target, MOTHER_RANGE)) {
            WATCH.remove(servant);
            return null;
        }
        MasterWatch watch = WATCH.computeIfAbsent(servant, k -> new MasterWatch());
        if (watch.target != target) {
            watch.target = target;
            watch.ticks = 1;
            return null; // 刚发现主人的新目标，先等延迟
        }
        if (++watch.ticks < MASTER_SYNC_DELAY) {
            return null;
        }
        return target;
    }

    private static boolean valid(SkeletonServant servant, @Nullable LivingEntity candidate, double range) {
        return candidate != null && candidate.isAlive() && legal(servant, candidate)
                && servant.distanceToSqr(candidate) <= range * range;
    }

    /** 合法性判定（阵营规则优先于距离）。 */
    public static boolean legal(LivingEntity self, @Nullable LivingEntity candidate) {
        if (candidate == null || candidate == self || !candidate.isAlive() || !candidate.isAttackable()) {
            return false;
        }
        if (TargetUtils.isPlayerInCreativeOrSpectator(candidate)) {
            return false;
        }
        if (candidate.isAlliedTo(self) || TeamUtils.isInSameTeam(self, candidate)) {
            return false; // 友军 / 同主人 / 队友 / 同队伍
        }
        if (candidate instanceof SkeletonServant servant && servant.isShadow()) {
            return false; // 无敌暗影军团
        }
        if (isPeaceful(candidate)) {
            return false; // 中立 / 和平动物
        }
        if (self instanceof ClashMob clashMob && !clashMob.canTargetByState(candidate)) {
            return false;
        }
        return self.canAttack(candidate);
    }

    /** 无仇恨的和平生物（按刷怪类别判断），不主动打。 */
    private static boolean isPeaceful(LivingEntity entity) {
        return switch (entity.getType().getCategory()) {
            case CREATURE, WATER_CREATURE, AMBIENT, WATER_AMBIENT -> true;
            default -> false;
        };
    }
}
