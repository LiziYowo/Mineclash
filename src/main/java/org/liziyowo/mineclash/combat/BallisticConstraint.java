package org.liziyowo.mineclash.combat;

/**
 * 抛物线发射的约束类型。
 *
 * <p>瞄准点（落点）由瞄准模式算出；下面的约束决定剩下的自由度如何求解：</p>
 * <ul>
 *     <li>{@link ArcHeuristic}：落点固定，飞行时间由“期望水平速度 + 期望拱高”启发式决定；</li>
 *     <li>{@link FixedFlightTime}：落点与飞行时间固定，反解初速度；</li>
 *     <li>{@link FixedSpeed}：落点与初速度大小固定，数值求解发射俯仰角（可有低/高两条弧线）；</li>
 *     <li>{@link FixedPitch}：落点与发射俯仰角固定，数值求解初速度大小；</li>
 *     <li>{@link FixedVelocity}：初速度大小与俯仰角都固定，不约束落点（落点由物理自然决定）。</li>
 * </ul>
 */
public sealed interface BallisticConstraint {

    /** 落点固定，飞行时间由期望水平均速与期望拱高决定。 */
    record ArcHeuristic(
            double horizontalSpeed,
            double arcHeightRatio,
            double arcMinHeight,
            double minFlightTicks,
            double maxFlightTicks
    ) implements BallisticConstraint {
        public ArcHeuristic {
            if (horizontalSpeed <= 0.0D) {
                throw new IllegalArgumentException("horizontalSpeed must be positive");
            }
            if (arcHeightRatio < 0.0D || arcMinHeight < 0.0D) {
                throw new IllegalArgumentException("arc heights must be non-negative");
            }
            validateTickRange(minFlightTicks, maxFlightTicks);
        }
    }

    /** 落点与飞行 tick 数都固定。 */
    record FixedFlightTime(double flightTicks) implements BallisticConstraint {
        public FixedFlightTime {
            if (flightTicks <= 0.0D) {
                throw new IllegalArgumentException("flightTicks must be positive");
            }
        }
    }

    /** 落点与初速度大小固定；在指定 tick 范围内求解俯仰角，highArc 选择高弧线解。 */
    record FixedSpeed(
            double speed,
            boolean highArc,
            double minFlightTicks,
            double maxFlightTicks
    ) implements BallisticConstraint {
        public FixedSpeed {
            if (speed <= 0.0D) {
                throw new IllegalArgumentException("speed must be positive");
            }
            validateTickRange(minFlightTicks, maxFlightTicks);
        }
    }

    /** 落点与发射俯仰角固定；在指定 tick 范围内求解初速度大小，highArc 选择高弧线解。 */
    record FixedPitch(
            double pitchRadians,
            boolean highArc,
            double minFlightTicks,
            double maxFlightTicks
    ) implements BallisticConstraint {
        public FixedPitch {
            validatePitch(pitchRadians);
            validateTickRange(minFlightTicks, maxFlightTicks);
        }
    }

    /** 初速度大小与发射俯仰角都固定，落点不参与约束。 */
    record FixedVelocity(double speed, double pitchRadians) implements BallisticConstraint {
        public FixedVelocity {
            if (speed <= 0.0D) {
                throw new IllegalArgumentException("speed must be positive");
            }
            validatePitch(pitchRadians);
        }
    }

    private static void validateTickRange(double minFlightTicks, double maxFlightTicks) {
        if (minFlightTicks <= 0.0D || maxFlightTicks < minFlightTicks) {
            throw new IllegalArgumentException("invalid flight tick range");
        }
    }

    private static void validatePitch(double pitchRadians) {
        if (!Double.isFinite(pitchRadians)
                || pitchRadians <= -Math.PI / 2.0D
                || pitchRadians >= Math.PI / 2.0D) {
            throw new IllegalArgumentException("pitch must be in (-90°, 90°)");
        }
    }
}
