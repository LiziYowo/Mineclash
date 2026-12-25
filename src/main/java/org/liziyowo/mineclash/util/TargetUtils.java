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
        return isWithinArea(center, radius, height, shape, target.getBoundingBox());
    }

    /**
     * 使用给定碰撞箱判断是否与范围相交。
     */
    public static boolean isWithinArea(Vec3 center, double radius, double height, AreaShape shape, AABB box) {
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
        return attackBox.intersects(entity.getBoundingBox());
    }

    /**
     * 攻击范围：以攻击者碰撞箱中心为轴，判断与目标击中箱相交的圆柱。
     *
     * <p>水平半径 = interaction_range + 攻击者碰撞箱宽度的一半；
     * 竖直半高由攻击类型决定：近战和不可对空的远程为攻击者高度 * 0.75，
     * 可对空的远程使用其攻击距离。目标离地时还必须落在该竖直半高范围内。</p>
     */
    public static boolean isInAttackRange(Entity center, LivingEntity target, double interactionRange,
                                          double verticalHalfHeight) {
        double radius = Math.max(interactionRange, 0.0D) + center.getBbWidth() * 0.5D;
        Vec3 centerPos = center.getBoundingBox().getCenter();
        return isWithinArea(centerPos, radius, verticalHalfHeight, AreaShape.CYLINDER, target.getBoundingBox())
                && isTargetReachableInHeight(centerPos, target, verticalHalfHeight);
    }

    /**
     * 近战攻击范围：与通用攻击范围相同，竖直半高固定为攻击者高度的 0.75 倍。
     */
    public static boolean isInMeleeRange(Entity center, LivingEntity target, double interactionRange) {
        return isInAttackRange(center, target, interactionRange, center.getBbHeight() * 0.75D);
    }

    /**
     * 目标离地时，是否仍处于以 {@code center} 为中心、上下各 {@code halfHeight} 的竖直范围内。
     * 在液体中或骑乘地面载具的目标不视为离地。
     */
    public static boolean isTargetReachableInHeight(Entity center, LivingEntity target, double halfHeight) {
        return isTargetReachableInHeight(center.getBoundingBox().getCenter(), target, halfHeight);
    }

    /**
     * 目标离地时，是否仍处于以 {@code center} 为中心、上下各 {@code halfHeight} 的竖直范围内。
     */
    public static boolean isTargetReachableInHeight(Vec3 center, LivingEntity target, double halfHeight) {
        if (target.onGround() || target.isInWater() || target.isInLava() || isOnGroundVehicle(target)) {
            return true;
        }
        return Math.abs(target.getBoundingBox().getCenter().y - center.y) <= halfHeight;
    }

    /**
     * 目标是否骑乘在地面载具上。乘客自身的 onGround 不一定可靠，需要追到根载具判断。
     */
    private static boolean isOnGroundVehicle(LivingEntity target) {
        Entity vehicle = target.getVehicle();
        if (vehicle == null) {
            return false;
        }
        while (vehicle.getVehicle() != null) {
            vehicle = vehicle.getVehicle();
        }
        return vehicle.onGround() || vehicle.isInWater() || vehicle.isInLava();
    }

    /** 判断实体是否与以 {@code center} 为中心的圆柱相交。 */
    public static boolean isWithinCylinder(Entity center, Entity target, double radius, double halfHeight) {
        AABB box = target instanceof LivingEntity living ? living.getBoundingBox() : target.getBoundingBox();
        return isWithinArea(center.getBoundingBox().getCenter(), radius, halfHeight, AreaShape.CYLINDER, box);
    }

    /** 以两个实体的位置（脚底原点）做球形距离判断。 */
    public static boolean isWithinDistance(Entity center, Entity target, double range) {
        return center.distanceToSqr(target) <= range * range;
    }
}
