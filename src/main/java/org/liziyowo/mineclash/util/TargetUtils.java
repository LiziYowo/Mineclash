package org.liziyowo.mineclash.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Predicate;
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
     * MineClash 的通用敌人过滤：排除自身、不可被视作敌人的实体、同队成员与创造/旁观玩家。
     */
    public static Predicate<LivingEntity> enemyFilter(Entity anchor) {
        return entity -> entity != anchor
                && entity.canBeSeenAsEnemy()
                && !TeamUtils.isInSameTeam(anchor, entity)
                && !isPlayerInCreativeOrSpectator(entity);
    }

    /**
     * 查询指定形状范围内的活体目标。
     *
     * @param height 仅圆柱体使用，表示中心上下各延伸的半高
     * @param filter 额外的目标过滤条件
     */
    public static List<LivingEntity> getEntitiesInArea(Level level, Vec3 center, double radius, double height,
                                                       AreaShape shape, Predicate<LivingEntity> filter) {
        double r = Math.max(radius, 0.0D);
        double h = Math.max(height, 0.0D);
        double yExtent = shape == AreaShape.CYLINDER ? h : r;
        AABB bounds = new AABB(
                center.x - r, center.y - yExtent, center.z - r,
                center.x + r, center.y + yExtent, center.z + r
        );

        return level.getEntitiesOfClass(LivingEntity.class, bounds)
                .stream()
                .filter(filter)
                .filter(entity -> isWithinArea(center, r, h, shape, entity))
                .collect(Collectors.toList());
    }

    /**
     * 判断目标碰撞箱是否与以 {@code center} 为中心、按 {@code shape} 定义的范围相交。
     * 距离按“中心到目标碰撞箱最近点”计算，因此体型较大的目标更容易被命中。
     */
    public static boolean isWithinArea(Vec3 center, double radius, double height, AreaShape shape, Entity target) {
        AABB box = target.getBoundingBox();
        double nx = Math.max(box.minX, Math.min(center.x, box.maxX));
        double ny = Math.max(box.minY, Math.min(center.y, box.maxY));
        double nz = Math.max(box.minZ, Math.min(center.z, box.maxZ));
        double dx = center.x - nx;
        double dy = center.y - ny;
        double dz = center.z - nz;

        return switch (shape) {
            case CUBE -> Math.abs(dx) <= radius && Math.abs(dy) <= radius && Math.abs(dz) <= radius;
            case SPHERE -> dx * dx + dy * dy + dz * dz <= radius * radius;
            case CYLINDER -> dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= height;
        };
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

    /** 以两个实体的位置（脚底原点）做球形距离判断。 */
    public static boolean isWithinDistance(Entity center, Entity target, double range) {
        return center.distanceToSqr(target) <= range * range;
    }
}
