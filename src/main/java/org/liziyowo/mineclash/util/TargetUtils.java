package org.liziyowo.mineclash.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 索敌与目标筛选相关工具。
 */
public final class TargetUtils {

    private TargetUtils() {
    }

    public static List<LivingEntity> getNearbyEntities(Entity centerEntity, boolean isSameTeam, double range) {
        return getNearbyEntities(centerEntity, isSameTeam, range, range, range);
    }

    public static List<LivingEntity> getNearbyEntities(Entity centerEntity, boolean isSameTeam, double xRange, double yRange, double zRange) {
        AABB boundingBox = centerEntity.getBoundingBox().inflate(xRange, yRange, zRange);

        return centerEntity.level().getEntitiesOfClass(LivingEntity.class, boundingBox)
                .stream()
                .filter(entity -> entity != centerEntity)
                .filter(entity -> entity.canBeSeenAsEnemy())
                .filter(entity -> isSameTeam == TeamUtils.isInSameTeam(centerEntity, entity))
                .filter(entity -> !isPlayerInCreativeOrSpectator(entity))
                .collect(Collectors.toList());
    }

    /**
     * 判断实体是否为创造或旁观者玩家。
     */
    public static boolean isPlayerInCreativeOrSpectator(Entity entity) {
        return entity instanceof Player player &&
                (player.isCreative() || player.isSpectator());
    }

    public static boolean isInRange(Entity center, LivingEntity entity, double range) {
        AABB attackBox = center.getBoundingBox().inflate(range);
        return attackBox.intersects(entity.getHitbox());
    }
}
