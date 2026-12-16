package org.liziyowo.mineclash.combat;

import net.minecraft.world.phys.Vec3;

/**
 * 抛物线约束求解结果。
 *
 * @param velocity    初始速度
 * @param flightTicks 对应飞行 tick 数
 */
public record BallisticSolution(Vec3 velocity, double flightTicks) {
}
