package org.liziyowo.mineclash.entity.ai;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.entity.mob.ClashMob;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-only fallback for ClashSpell's player orders. Never retain an entity or a level in a mark. */
final class CardOrders {
    static final int DURATION = 200;
    static final double REACH = 32;
    private static final Map<ServerPlayer, Mark> ACTIVE = new WeakHashMap<>();

    private CardOrders() {}

    static @Nullable UUID owner(Entity entity) {
        UUID controller = CRLeveled.controller(entity);
        if (controller != null) return controller;
        return entity instanceof OwnableEntity owned ? owned.getOwnerUUID() : null;
    }

    record Mark(ResourceKey<Level> dimension, UUID focus, EntityType<?> type, Vec3 origin,
                long expires, UUID controller, UUID formation, UUID mount, String team) {
        boolean covers(LivingEntity candidate) {
            // Players must be individually designated, even if they belong to the same team.
            if (candidate instanceof Player || candidate.distanceToSqr(origin) > 16 * 16) return false;
            UUID master = owner(candidate);
            return candidate.getType() == type || focus.equals(master) || candidate.getUUID().equals(controller)
                    || controller != null && controller.equals(master)
                    || formation != null && formation.equals(SquadRelations.leaderId(candidate))
                    || mount.equals(candidate.getRootVehicle().getUUID())
                    || team != null && candidate.getTeam() != null && team.equals(candidate.getTeam().getName());
        }

        @Nullable LivingEntity priority(ClashMob unit) {
            if (!(unit.level() instanceof net.minecraft.server.level.ServerLevel world)
                    || !(world.getEntity(focus) instanceof LivingEntity target)
                    || unit.distanceToSqr(target) > REACH * REACH || !SummonOrders.legal(unit, target)) return null;
            return target;
        }
    }

    static void record(ServerPlayer player, DamageSource source, LivingEntity target) {
        if (!source.is(DamageTypes.PLAYER_ATTACK)
                && !(source.is(DamageTypeTags.IS_PROJECTILE)
                && source.getDirectEntity() instanceof Projectile shot && shot.getOwner() == player)) return;
        if (player.isSpectator() || target.isSpectator() || player.level() != target.level()
                || SquadRelations.shadow(target) || SquadRelations.sameSide(player, target)
                || player.isAlliedTo(target) || target.isAlliedTo(player)
                || player.getUUID().equals(owner(target))) return;
        if (target instanceof Player other && !CardTargeting.pvp(player, other)) return;
        // Include killing blows so nearby members of the same formation can still be engaged.
        ACTIVE.put(player, new Mark(player.level().dimension(), target.getUUID(), target.getType(),
                target.position(), player.serverLevel().getGameTime() + DURATION, owner(target),
                SquadRelations.leaderId(target), target.getRootVehicle().getUUID(),
                target.getTeam() == null ? null : target.getTeam().getName()));
    }

    static @Nullable Mark current(ServerPlayer player) {
        Mark mark = ACTIVE.get(player);
        if (mark != null && (player.level().dimension() != mark.dimension() || player.isSpectator()
                || player.isRemoved() || player.serverLevel().getGameTime() > mark.expires())) {
            ACTIVE.remove(player);
            return null;
        }
        return mark;
    }
}
