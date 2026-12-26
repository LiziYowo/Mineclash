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

/** 记分板队伍优先。未分队时才使用编队和出牌者关系。 */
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

    /** 直接比较记分板队伍，避免在 Entity.isAlliedTo 中互相调用。 */
    public static boolean sameSide(@Nullable Entity first, @Nullable Entity second) {
        if (first == null || second == null) return false;
        Entity a = source(first);
        Entity b = source(second);
        if (a == b) return true;
        UUID firstPlayer = CRLeveled.controller(a);
        UUID secondPlayer = CRLeveled.controller(b);
        // Never attack the player who deployed this card, even after a manual split.
        if (a.getUUID().equals(secondPlayer) || b.getUUID().equals(firstPlayer)) return true;
        var firstTeam = a.getTeam();
        var secondTeam = b.getTeam();
        if (firstTeam != null && secondTeam != null) return firstTeam.isAlliedTo(secondTeam);
        return sameFormation(a, b) || sameFormation(b, a)
                || firstPlayer != null && firstPlayer.equals(secondPlayer);
    }

    public static boolean shadow(@Nullable Object unit) {
        return unit instanceof SkeletonServant servant && servant.isShadow();
    }
}
