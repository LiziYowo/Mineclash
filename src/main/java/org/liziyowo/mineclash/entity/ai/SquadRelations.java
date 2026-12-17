package org.liziyowo.mineclash.entity.ai;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.mob.ClashWitch;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.entity.mob.SkeletonGeneral;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;

import java.util.UUID;

/**
 * 一次召唤的阵营由队长决定。女巫产出的每一波骷髅都保留同一个队长 UUID。
 * 不创建记分板队伍，不改玩家的队名，也不要求队长所在区块保持加载。
 */
public final class SquadRelations {
    private SquadRelations() {}

    public static @Nullable UUID leaderId(@Nullable Entity unit) {
        if (unit instanceof SkeletonServant servant) return servant.getOwnerUUID();
        if (unit instanceof ClashWitch || unit instanceof SkeletonGeneral) return unit.getUUID();
        return null;
    }

    /** 只解析一次发射者，避免投射物错误地把自己的施法者当成敌人。 */
    public static Entity source(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity living) return living;
        return entity;
    }

    public static boolean sameFormation(@Nullable Entity first, @Nullable Entity second) {
        if (first == null || second == null) return false;
        UUID id = leaderId(first);
        return id != null && (id.equals(second.getUUID()) || id.equals(leaderId(second)));
    }

    /** 双向检查。原版记分板仍由 Entity.isAlliedTo 处理，这里不反调它以免递归。 */
    public static boolean sameSide(@Nullable Entity first, @Nullable Entity second) {
        if (first == null || second == null) return false;
        Entity a = source(first);
        Entity b = source(second);
        if (a == b || sameFormation(a, b) || sameFormation(b, a)) return true;
        UUID firstPlayer = CRLeveled.controller(a);
        UUID secondPlayer = CRLeveled.controller(b);
        return firstPlayer != null && (firstPlayer.equals(b.getUUID()) || firstPlayer.equals(secondPlayer))
                || secondPlayer != null && secondPlayer.equals(a.getUUID());
    }

    public static boolean shadow(@Nullable Object unit) {
        return unit instanceof SkeletonServant servant && servant.isShadow();
    }
}
