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
    private final double straightFlightTicks;
    private final double aimDistanceLiftPerDistanceSquared;
    private final double minSpeed;
    private final double maxSpeed;
    private final BallisticParameters ballistic;

    private RangedAttackProfile(Builder builder) {
        this.trajectory = builder.trajectory;
        this.aimMode = builder.aimMode;
        this.launchPoint = builder.launchPoint;
        this.aimHeight = builder.aimHeight;
        this.straightFlightTicks = builder.straightFlightTicks;
        this.aimDistanceLiftPerDistanceSquared = builder.aimDistanceLiftPerDistanceSquared;
        this.minSpeed = builder.minSpeed;
        this.maxSpeed = builder.maxSpeed;
        this.ballistic = builder.ballistic;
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

    /**
     * STRAIGHT 轨迹用于按飞行时间预判的 tick 数；由调用方根据弹体的飞行模型计算。
     */
    public double straightFlightTicks() {
        return straightFlightTicks;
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

    /**
     * 发射点相对射手的位置。
     *
     * @param forwardOffset  沿射手视线的水平前移距离
     * @param verticalOffset 以脚底或眼睛高度为基准的竖直偏移
     * @param eyeHeight      为 true 时以眼睛高度为基准，否则以脚底高度为基准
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
     * 抛物线弹道参数：物理模型 + 求解约束 + 目标预判参数。
     */
    public record BallisticParameters(
            BallisticPhysics physics,
            BallisticConstraint constraint,
            double maxLeadSpeed,
            int predictionIterations
    ) {
        public BallisticParameters {
            Objects.requireNonNull(physics, "physics");
            Objects.requireNonNull(constraint, "constraint");
            if (!Double.isFinite(maxLeadSpeed) || maxLeadSpeed < 0.0D) {
                throw new IllegalArgumentException("maxLeadSpeed must be non-negative");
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
        private double straightFlightTicks;
        private double aimDistanceLiftPerDistanceSquared;
        private double minSpeed;
        private double maxSpeed;
        private BallisticParameters ballistic;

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

        public Builder straightFlightTicks(double straightFlightTicks) {
            if (!Double.isFinite(straightFlightTicks) || straightFlightTicks < 0.0D) {
                throw new IllegalArgumentException("straightFlightTicks must be non-negative");
            }
            this.straightFlightTicks = straightFlightTicks;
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

        public RangedAttackProfile build() {
            if (trajectory == TrajectoryMode.BALLISTIC && ballistic == null) {
                throw new IllegalStateException("BALLISTIC trajectory requires ballistic parameters");
            }
            if (aimMode == AimMode.LEAD_BY_FLIGHT) {
                if (trajectory == TrajectoryMode.BALLISTIC) {
                    if (ballistic.constraint() instanceof BallisticConstraint.FixedVelocity) {
                        throw new IllegalStateException("LEAD_BY_FLIGHT requires a target-solving BALLISTIC trajectory");
                    }
                } else if (straightFlightTicks <= 0.0D) {
                    throw new IllegalStateException("STRAIGHT LEAD_BY_FLIGHT requires straightFlightTicks");
                }
            }
            if (trajectory == TrajectoryMode.STRAIGHT && maxSpeed <= 0.0D) {
                throw new IllegalStateException("STRAIGHT trajectory requires a positive speed");
            }
            if (minSpeed < 0.0D || maxSpeed < minSpeed) {
                throw new IllegalStateException("invalid speed range");
            }
            return new RangedAttackProfile(this);
        }
    }
}
