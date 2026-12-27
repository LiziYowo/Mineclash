package org.liziyowo.mineclash.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 范围（溅射）攻击共用的目标查询与遍历工具。
 *
 * <p>这里只负责“找出范围内的目标并逐个执行回调”，伤害来源、状态效果、击退、破盾等
 * 攻击特有逻辑由调用方通过 {@code filter} 与 {@code action} 提供。判定形状与距离规则
 * 见 {@link AreaShape} 与 {@link TargetUtils#isWithinArea}。</p>
 */
public final class SplashUtils {

    private SplashUtils() {
    }

    public static void forEachInSphere(Level level, Vec3 center, double radius,
                                       Predicate<LivingEntity> filter, Consumer<LivingEntity> action) {
        forEachInArea(level, center, radius, radius, AreaShape.SPHERE, filter, action);
    }

    /** 球形范围，并额外要求目标在 {@code targetHalfHeight} 的竖直可命中范围内。 */
    public static void forEachInSphere(Level level, Vec3 center, double radius, double targetHalfHeight,
                                       Predicate<LivingEntity> filter, Consumer<LivingEntity> action) {
        forEachInArea(level, center, radius, radius, AreaShape.SPHERE,
                filter.and(entity -> TargetUtils.isTargetReachableInHeight(center, entity, targetHalfHeight)),
                action);
    }

    public static void forEachInCylinder(Level level, Vec3 center, double radius, double halfHeight,
                                         Predicate<LivingEntity> filter, Consumer<LivingEntity> action) {
        forEachInArea(level, center, radius, halfHeight, AreaShape.CYLINDER, filter, action);
    }

    /** 圆柱范围，并额外要求目标在 {@code targetHalfHeight} 的竖直可命中范围内。 */
    public static void forEachInCylinder(Level level, Vec3 center, double radius, double halfHeight,
                                         double targetHalfHeight,
                                         Predicate<LivingEntity> filter, Consumer<LivingEntity> action) {
        forEachInArea(level, center, radius, halfHeight, AreaShape.CYLINDER,
                filter.and(entity -> TargetUtils.isTargetReachableInHeight(center, entity, targetHalfHeight)),
                action);
    }

    /** 使用 MineClash 通用敌人过滤，对球形范围内的目标执行回调。 */
    public static void forEachEnemyInSphere(Entity anchor, Vec3 center, double radius,
                                            Consumer<LivingEntity> action) {
        forEachInArea(anchor.level(), center, radius, radius, AreaShape.SPHERE, TargetUtils.enemyFilter(anchor), action);
    }

    public static void forEachEnemyInSphere(Entity anchor, Vec3 center, double radius, double targetHalfHeight,
                                            Consumer<LivingEntity> action) {
        forEachInArea(anchor.level(), center, radius, radius, AreaShape.SPHERE,
                TargetUtils.enemyFilter(anchor)
                        .and(entity -> TargetUtils.isTargetReachableInHeight(center, entity, targetHalfHeight)),
                action);
    }

    /** 使用 MineClash 通用敌人过滤，对圆柱范围内的目标执行回调。 */
    public static void forEachEnemyInCylinder(Entity anchor, Vec3 center, double radius, double halfHeight,
                                              Consumer<LivingEntity> action) {
        forEachInArea(anchor.level(), center, radius, halfHeight, AreaShape.CYLINDER, TargetUtils.enemyFilter(anchor), action);
    }

    public static void forEachEnemyInCylinder(Entity anchor, Vec3 center, double radius, double halfHeight,
                                              double targetHalfHeight, Consumer<LivingEntity> action) {
        forEachInArea(anchor.level(), center, radius, halfHeight, AreaShape.CYLINDER,
                TargetUtils.enemyFilter(anchor)
                        .and(entity -> TargetUtils.isTargetReachableInHeight(center, entity, targetHalfHeight)),
                action);
    }

    public static List<LivingEntity> findEnemiesInCylinder(Entity anchor, Vec3 center, double radius, double halfHeight) {
        return TargetUtils.getEntitiesInArea(anchor.level(), center, radius, halfHeight, AreaShape.CYLINDER,
                TargetUtils.enemyFilter(anchor));
    }

    public static List<LivingEntity> findEnemiesInCylinder(Entity anchor, Vec3 center, double radius, double halfHeight,
                                                           double targetHalfHeight) {
        return TargetUtils.getEntitiesInArea(anchor.level(), center, radius, halfHeight, AreaShape.CYLINDER,
                TargetUtils.enemyFilter(anchor)
                        .and(entity -> TargetUtils.isTargetReachableInHeight(center, entity, targetHalfHeight)));
    }

    private static void forEachInArea(Level level, Vec3 center, double radius, double height, AreaShape shape,
                                      Predicate<LivingEntity> filter, Consumer<LivingEntity> action) {
        for (LivingEntity target : TargetUtils.getEntitiesInArea(level, center, radius, height, shape, filter)) {
            action.accept(target);
        }
    }
}
