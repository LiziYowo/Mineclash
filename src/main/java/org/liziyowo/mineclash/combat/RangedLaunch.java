package org.liziyowo.mineclash.combat;

import net.minecraft.world.phys.Vec3;

/**
 * 统一弹道计算的结果。
 *
 * @param launchPoint 发射点
 * @param aimPoint    瞄准点（已计入目标预判与高度补偿）
 * @param velocity    初始速度（HOMING 时为初始冲量，HITSCAN 时为零）
 * @param flightTicks 抛物线弹道解算出的飞行 tick 数（非抛物线模式为 0）
 * @param trajectory  弹道模式
 */
public record RangedLaunch(Vec3 launchPoint, Vec3 aimPoint, Vec3 velocity, double flightTicks,
                           TrajectoryMode trajectory) {
}
