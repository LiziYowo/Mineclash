package org.liziyowo.mineclash.combat;

import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleUnaryOperator;

/**
 * 远程攻击的纯数学弹道工具。
 */
public final class BallisticsUtils {
    private static final double SCAN_STEP_TICKS = 0.25D;
    private static final double ROOT_TOLERANCE_TICKS = 1.0E-4D;

    private BallisticsUtils() {
    }

    /** 前 n 个 tick 的速度衰减系数之和，即 sum(drag^k)，k = 0..n-1。 */
    public static double dragSum(double ticks, double drag) {
        if (ticks <= 0.0D) {
            return 0.0D;
        }
        if (Math.abs(1.0D - drag) < 1.0E-9D) {
            return ticks;
        }
        return (1.0D - Math.pow(drag, ticks)) / (1.0D - drag);
    }

    /**
     * 竖直方向重力项的系数和：sum_{k=0}^{n-1} sum_{j=0}^{k-1} verticalDrag^j。
     * 等价于在“位置 += 速度，随后按模型更新速度”的离散积分下累计的重力位移。
     */
    private static double verticalGravityTerm(double ticks, double verticalDrag) {
        if (Math.abs(1.0D - verticalDrag) < 1.0E-9D) {
            return ticks * (ticks - 1.0D) * 0.5D;
        }
        return (ticks - dragSum(ticks, verticalDrag)) / (1.0D - verticalDrag);
    }

    /** 由期望拱高反推飞行 tick 数：T = sqrt(8h / g)。 */
    public static double arcFlightTicks(double horizontalDistance, double gravity,
                                        double arcHeightRatio, double arcMinHeight) {
        double height = arcMinHeight + horizontalDistance * arcHeightRatio;
        return Math.sqrt(8.0D * height / gravity);
    }

    /**
     * 在给定飞行 tick 数下反解初速度，使弹体到达瞄准点。
     * 支持水平/竖直阻力分离，以及“先扣重力再乘阻力”的 LivingEntity 模型。
     */
    public static Vec3 solveVelocityForTime(Vec3 launchPoint, Vec3 aimPoint, double flightTicks,
                                            BallisticPhysics physics) {
        double horizontalSum = dragSum(flightTicks, physics.horizontalDrag());
        double verticalSum = dragSum(flightTicks, physics.verticalDrag());
        double gravityConstant = physics.gravityBeforeVerticalDrag()
                ? physics.gravity() * physics.verticalDrag()
                : physics.gravity();
        double gravityTerm = verticalGravityTerm(flightTicks, physics.verticalDrag());
        double vx = (aimPoint.x - launchPoint.x) / horizontalSum;
        double vy = ((aimPoint.y - launchPoint.y) + gravityConstant * gravityTerm) / verticalSum;
        double vz = (aimPoint.z - launchPoint.z) / horizontalSum;
        return new Vec3(vx, vy, vz);
    }

    /**
     * 固定初速度大小，搜索满足落点的飞行 tick 数（可有低/高两条弧线解）。
     */
    public static BallisticSolution solveFixedSpeed(Vec3 launchPoint, Vec3 aimPoint, double speed,
                                                    BallisticPhysics physics, double minFlightTicks,
                                                    double maxFlightTicks, boolean highArc) {
        DoubleUnaryOperator error = ticks ->
                solveVelocityForTime(launchPoint, aimPoint, ticks, physics).length() - speed;
        double ticks = findRootByScan(error, minFlightTicks, maxFlightTicks, highArc, "fixed speed");
        return new BallisticSolution(solveVelocityForTime(launchPoint, aimPoint, ticks, physics), ticks);
    }

    /**
     * 固定初速度在允许的飞行时间内没有精确解时的兜底：
     * 选取所需初速度与目标速度最接近的飞行时间，尽量保持弹道形状。
     * 目标过近或过远时固定速度本来就不可能恰好命中，这里保证仍能发射而不是抛异常。
     */
    public static BallisticSolution solveFixedSpeedClosest(Vec3 launchPoint, Vec3 aimPoint, double speed,
                                                           BallisticPhysics physics, double minFlightTicks,
                                                           double maxFlightTicks) {
        int steps = Math.max(1, (int) Math.ceil((maxFlightTicks - minFlightTicks) / SCAN_STEP_TICKS));
        double bestTicks = minFlightTicks;
        double bestError = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= steps; i++) {
            double ticks = minFlightTicks + (maxFlightTicks - minFlightTicks) * i / steps;
            double requiredSpeed = solveVelocityForTime(launchPoint, aimPoint, ticks, physics).length();
            if (!Double.isFinite(requiredSpeed)) {
                continue;
            }
            double error = Math.abs(requiredSpeed - speed);
            if (error < bestError) {
                bestError = error;
                bestTicks = ticks;
            }
        }
        return new BallisticSolution(solveVelocityForTime(launchPoint, aimPoint, bestTicks, physics), bestTicks);
    }

    /**
     * 固定发射俯仰角，搜索满足落点的飞行 tick 数并求出初速度大小。
     */
    public static BallisticSolution solveFixedPitch(Vec3 launchPoint, Vec3 aimPoint, double pitchRadians,
                                                    BallisticPhysics physics, double minFlightTicks,
                                                    double maxFlightTicks, boolean highArc) {
        double dx = aimPoint.x - launchPoint.x;
        double dy = aimPoint.y - launchPoint.y;
        double dz = aimPoint.z - launchPoint.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double cos = Math.cos(pitchRadians);
        double sin = Math.sin(pitchRadians);
        if (horizontal < 1.0E-6D) {
            throw new IllegalStateException("Fixed pitch requires a horizontal target offset");
        }
        if (cos <= 1.0E-9D) {
            throw new IllegalStateException("Fixed pitch must have a positive horizontal component");
        }
        double gravityConstant = physics.gravityBeforeVerticalDrag()
                ? physics.gravity() * physics.verticalDrag()
                : physics.gravity();
        DoubleUnaryOperator error = ticks -> {
            double vh = horizontal / dragSum(ticks, physics.horizontalDrag());
            double vy = vh * (sin / cos);
            double verticalDisplacement = vy * dragSum(ticks, physics.verticalDrag())
                    - gravityConstant * verticalGravityTerm(ticks, physics.verticalDrag());
            return verticalDisplacement - dy;
        };
        double ticks = findRootByScan(error, minFlightTicks, maxFlightTicks, highArc, "fixed pitch");
        double vh = horizontal / dragSum(ticks, physics.horizontalDrag());
        double speed = vh / cos;
        Vec3 horizontalDir = new Vec3(dx / horizontal, 0.0D, dz / horizontal);
        return new BallisticSolution(velocityForSpeedAndPitch(horizontalDir, speed, pitchRadians), ticks);
    }

    /** 已知水平方向、初速度和俯仰角时的初速度向量。 */
    public static Vec3 velocityForSpeedAndPitch(Vec3 horizontalDir, double speed, double pitchRadians) {
        double cos = Math.cos(pitchRadians);
        double sin = Math.sin(pitchRadians);
        return new Vec3(horizontalDir.x * cos * speed, sin * speed, horizontalDir.z * cos * speed);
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
    public static double estimatePathLength(Vec3 velocity, double ticks, BallisticPhysics physics) {
        double x = velocity.x;
        double y = velocity.y;
        double z = velocity.z;
        double length = 0.0D;
        for (int i = 0; i < (int) Math.ceil(ticks); i++) {
            length += Math.sqrt(x * x + y * y + z * z);
            if (physics.gravityBeforeVerticalDrag()) {
                x *= physics.horizontalDrag();
                z *= physics.horizontalDrag();
                y = (y - physics.gravity()) * physics.verticalDrag();
            } else {
                x *= physics.horizontalDrag();
                z *= physics.horizontalDrag();
                y = y * physics.verticalDrag() - physics.gravity();
            }
        }
        return length;
    }

    private static double findRootByScan(DoubleUnaryOperator error, double minFlightTicks,
                                         double maxFlightTicks, boolean highArc, String description) {
        double first = Double.NaN;
        double last = Double.NaN;
        double a = minFlightTicks;
        double fa = error.applyAsDouble(a);
        if (!Double.isFinite(fa)) {
            throw new IllegalStateException("Non-finite ballistic error for " + description);
        }
        if (fa == 0.0D) {
            first = a;
            last = a;
        }
        int steps = Math.max(1, (int) Math.ceil((maxFlightTicks - minFlightTicks) / SCAN_STEP_TICKS));
        for (int i = 1; i <= steps; i++) {
            double b = minFlightTicks + (maxFlightTicks - minFlightTicks) * i / steps;
            double fb = error.applyAsDouble(b);
            if (!Double.isFinite(fb)) {
                throw new IllegalStateException("Non-finite ballistic error for " + description);
            }
            if (fb == 0.0D) {
                if (Double.isNaN(first)) {
                    first = b;
                }
                last = b;
            } else if (fa != 0.0D && fa * fb < 0.0D) {
                double root = bisect(error, a, b, fa, fb);
                if (Double.isNaN(first)) {
                    first = root;
                }
                last = root;
            }
            a = b;
            fa = fb;
        }
        if (Double.isNaN(first)) {
            throw new IllegalStateException("No ballistic solution for " + description
                    + " within tick range [" + minFlightTicks + ", " + maxFlightTicks + "]");
        }
        return highArc ? last : first;
    }

    private static double bisect(DoubleUnaryOperator error, double a, double b, double fa, double fb) {
        for (int i = 0; i < 100 && (b - a) > ROOT_TOLERANCE_TICKS; i++) {
            double mid = (a + b) * 0.5D;
            double fm = error.applyAsDouble(mid);
            if (fm == 0.0D) {
                return mid;
            }
            if (fa * fm < 0.0D) {
                b = mid;
                fb = fm;
            } else {
                a = mid;
                fa = fm;
            }
        }
        return (a + b) * 0.5D;
    }
}
