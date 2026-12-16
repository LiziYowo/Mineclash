package org.liziyowo.mineclash.combat;

import java.util.Objects;

/**
 * 一次远程攻击的瞄准与发射配置。
 */
public final class RangedAttackProfile {
    private final TrajectoryMode trajectory;
    private final AimMode aimMode;
    private final LaunchPoint launchPoint;
    private final double aimHeight;
    private final double aimDistanceLiftPerDistanceSquared;
    private final double minSpeed;
    private final double maxSpeed;
    private final BallisticParameters ballistic;
    private final double homingHorizontalSpeed;
    private final double homingVerticalSpeed;

    private RangedAttackProfile(Builder builder) {
        this.trajectory = builder.trajectory;
        this.aimMode = builder.aimMode;
        this.launchPoint = builder.launchPoint;
        this.aimHeight = builder.aimHeight;
        this.aimDistanceLiftPerDistanceSquared = builder.aimDistanceLiftPerDistanceSquared;
        this.minSpeed = builder.minSpeed;
        this.maxSpeed = builder.maxSpeed;
        this.ballistic = builder.ballistic;
        this.homingHorizontalSpeed = builder.homingHorizontalSpeed;
        this.homingVerticalSpeed = builder.homingVerticalSpeed;
    }

    public static Builder builder(TrajectoryMode trajectory) {
        return new Builder(trajectory);
    }

    public TrajectoryMode trajectory() {
        return trajectory;
    }

    public AimMode aimMode() {
        return aimMode;
    }

    public LaunchPoint launchPoint() {
        return launchPoint;
    }

    public double aimHeight() {
        return aimHeight;
    }

    public double aimDistanceLiftPerDistanceSquared() {
        return aimDistanceLiftPerDistanceSquared;
    }

    public double minSpeed() {
        return minSpeed;
    }

    public double maxSpeed() {
        return maxSpeed;
    }

    public BallisticParameters ballistic() {
        return ballistic;
    }

    public double homingHorizontalSpeed() {
        return homingHorizontalSpeed;
    }

    public double homingVerticalSpeed() {
        return homingVerticalSpeed;
    }

    /**
     * 发射点相对射手的位置。
     *
     * @param forwardOffset 沿射手视线的水平前移距离
     * @param verticalOffset 以脚底或眼睛高度为基准的竖直偏移
     * @param eyeHeight 为 true 时以眼睛高度为基准，否则以脚底高度为基准
     */
    public record LaunchPoint(double forwardOffset, double verticalOffset, boolean eyeHeight) {
        public static LaunchPoint feet(double forwardOffset, double verticalOffset) {
            return new LaunchPoint(forwardOffset, verticalOffset, false);
        }

        public static LaunchPoint eye(double forwardOffset, double verticalOffset) {
            return new LaunchPoint(forwardOffset, verticalOffset, true);
        }
    }

    /**
     * 抛物线弹道解算参数。
     *
     * @param gravity               弹体受到的重力（格 / tick²）
     * @param airResistance         空气中每 tick 保留的速度比例
     * @param horizontalSpeed       期望的水平平均速度（格 / tick）
     * @param arcHeightRatio        期望拱高与水平距离的比例
     * @param arcMinHeight          期望拱高下限（格）
     * @param minFlightTicks        最短飞行 tick 数
     * @param maxFlightTicks        最长飞行 tick 数
     * @param maxLeadSpeed          预判时限制的目标每 tick 位移上限
     * @param predictionIterations  预判迭代次数
     */
    public record BallisticParameters(
            double gravity,
            double airResistance,
            double horizontalSpeed,
            double arcHeightRatio,
            double arcMinHeight,
            double minFlightTicks,
            double maxFlightTicks,
            double maxLeadSpeed,
            int predictionIterations
    ) {
        public BallisticParameters {
            if (gravity <= 0.0D) {
                throw new IllegalArgumentException("gravity must be positive");
            }
            if (airResistance <= 0.0D || airResistance >= 1.0D) {
                throw new IllegalArgumentException("airResistance must be in (0, 1)");
            }
            if (horizontalSpeed <= 0.0D) {
                throw new IllegalArgumentException("horizontalSpeed must be positive");
            }
            if (minFlightTicks <= 0.0D || maxFlightTicks < minFlightTicks) {
                throw new IllegalArgumentException("invalid flight tick range");
            }
            if (predictionIterations <= 0) {
                throw new IllegalArgumentException("predictionIterations must be positive");
            }
        }
    }

    public static final class Builder {
        private final TrajectoryMode trajectory;
        private AimMode aimMode = AimMode.CURRENT;
        private LaunchPoint launchPoint = LaunchPoint.feet(0.0D, 0.0D);
        private double aimHeight;
        private double aimDistanceLiftPerDistanceSquared;
        private double minSpeed;
        private double maxSpeed;
        private BallisticParameters ballistic;
        private double homingHorizontalSpeed;
        private double homingVerticalSpeed;

        private Builder(TrajectoryMode trajectory) {
            this.trajectory = Objects.requireNonNull(trajectory, "trajectory");
        }

        public Builder launchPoint(LaunchPoint launchPoint) {
            this.launchPoint = Objects.requireNonNull(launchPoint, "launchPoint");
            return this;
        }

        public Builder aim(AimMode aimMode, double aimHeight) {
            return aim(aimMode, aimHeight, 0.0D);
        }

        public Builder aim(AimMode aimMode, double aimHeight, double aimDistanceLiftPerDistanceSquared) {
            this.aimMode = Objects.requireNonNull(aimMode, "aimMode");
            this.aimHeight = aimHeight;
            this.aimDistanceLiftPerDistanceSquared = aimDistanceLiftPerDistanceSquared;
            return this;
        }

        public Builder speed(double speed) {
            return speedRange(speed, speed);
        }

        public Builder speedRange(double minSpeed, double maxSpeed) {
            this.minSpeed = minSpeed;
            this.maxSpeed = maxSpeed;
            return this;
        }

        public Builder ballistic(BallisticParameters ballistic) {
            this.ballistic = ballistic;
            return this;
        }

        public Builder homing(double horizontalSpeed, double verticalSpeed) {
            this.homingHorizontalSpeed = horizontalSpeed;
            this.homingVerticalSpeed = verticalSpeed;
            return this;
        }

        public RangedAttackProfile build() {
            if (trajectory == TrajectoryMode.BALLISTIC && ballistic == null) {
                throw new IllegalStateException("BALLISTIC trajectory requires ballistic parameters");
            }
            if (aimMode == AimMode.LEAD_BY_FLIGHT && trajectory != TrajectoryMode.BALLISTIC) {
                throw new IllegalStateException("LEAD_BY_FLIGHT requires BALLISTIC trajectory");
            }
            if (trajectory == TrajectoryMode.STRAIGHT && maxSpeed <= 0.0D) {
                throw new IllegalStateException("STRAIGHT trajectory requires a positive speed");
            }
            if (trajectory == TrajectoryMode.HOMING && homingHorizontalSpeed <= 0.0D) {
                throw new IllegalStateException("HOMING trajectory requires a positive horizontal speed");
            }
            if (minSpeed < 0.0D || maxSpeed < minSpeed) {
                throw new IllegalStateException("invalid speed range");
            }
            return new RangedAttackProfile(this);
        }
    }
}
