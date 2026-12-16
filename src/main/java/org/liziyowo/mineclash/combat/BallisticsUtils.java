package org.liziyowo.mineclash.combat;

import net.minecraft.world.phys.Vec3;

/**
 * 远程攻击的纯数学弹道工具。
 */
public final class BallisticsUtils {

    private BallisticsUtils() {
    }

    /** 前 n 个 tick 的速度衰减系数之和，即 sum(airResistance^k)，k = 0..n-1。 */
    public static double dragSum(double ticks, double airResistance) {
        double drag = 1.0D - airResistance;
        if (drag <= 0.0D) {
            throw new IllegalArgumentException("airResistance must be less than 1");
        }
        return (1.0D - Math.pow(airResistance, ticks)) / drag;
    }

    /** 由期望拱高反推飞行 tick 数：T = sqrt(8h / g)。 */
    public static double arcFlightTicks(double horizontalDistance, double gravity,
                                        double arcHeightRatio, double arcMinHeight) {
        double height = arcMinHeight + horizontalDistance * arcHeightRatio;
        return Math.sqrt(8.0D * height / gravity);
    }

    /**
     * 按空气阻力下的离散积分反解初速度，使弹体在 {@code flightTicks} 个 tick 后到达瞄准点。
     */
    public static Vec3 solveBallisticVelocity(Vec3 launchPoint, Vec3 aimPoint, double flightTicks,
                                              double gravity, double airResistance) {
        double sum = dragSum(flightTicks, airResistance);
        double drag = 1.0D - airResistance;
        double dx = aimPoint.x - launchPoint.x;
        double dy = aimPoint.y - launchPoint.y;
        double dz = aimPoint.z - launchPoint.z;
        double vy = (dy + (gravity / drag) * (flightTicks - sum)) / sum;
        return new Vec3(dx / sum, vy, dz / sum);
    }

    /** 把目标每 tick 的位移限制在 {@code maxLeadSpeed} 以内，并只保留水平分量。 */
    public static Vec3 limitLead(Vec3 motion, double maxLeadSpeed) {
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        if (horizontal < 1.0E-6D || maxLeadSpeed <= 0.0D) {
            return Vec3.ZERO;
        }
        double scale = Math.min(1.0D, maxLeadSpeed / horizontal);
        return new Vec3(motion.x * scale, 0.0D, motion.z * scale);
    }

    /** 按初始速度模拟指定 tick 数，估算这一段的路径长度（格）。 */
    public static double estimatePathLength(Vec3 velocity, double ticks, double gravity, double airResistance) {
        double x = velocity.x;
        double y = velocity.y;
        double z = velocity.z;
        double length = 0.0D;
        for (int i = 0; i < (int) Math.ceil(ticks); i++) {
            length += Math.sqrt(x * x + y * y + z * z);
            x *= airResistance;
            y = y * airResistance - gravity;
            z *= airResistance;
        }
        return length;
    }
}
