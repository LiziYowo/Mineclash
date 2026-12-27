package org.liziyowo.mineclash.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 远程攻击的统一发射服务：计算发射点、瞄准点与初速度，并交给调用方创建弹体或执行效果。
 */
public final class RangedAttackService {

    private RangedAttackService() {
    }

    @FunctionalInterface
    public interface ProjectileFactory<T extends Projectile> {
        @Nullable
        T create(Level level, LivingEntity shooter, RangedLaunch launch);
    }

    public static RangedLaunch resolve(LivingEntity shooter, LivingEntity target, RangedAttackProfile profile) {
        return resolve(shooter, target, profile, Vec3.ZERO);
    }

    public static RangedLaunch resolve(LivingEntity shooter, LivingEntity target, RangedAttackProfile profile,
                                       Vec3 targetMotion) {
        Vec3 launchPoint = launchPoint(shooter, profile.launchPoint());
        if (profile.trajectory() == TrajectoryMode.BALLISTIC) {
            return resolveBallistic(shooter, target, profile, launchPoint, targetMotion);
        }

        double speed = speed(shooter, profile);
        Vec3 aimPoint = aimPoint(shooter, target, profile, targetMotion, profile.straightFlightTicks());
        Vec3 direction = aimPoint.subtract(launchPoint);
        Vec3 velocity = direction.lengthSqr() > 1.0E-12D ? direction.normalize().scale(speed) : Vec3.ZERO;
        return new RangedLaunch(launchPoint, aimPoint, velocity, 0.0D, profile.trajectory());
    }

    /**
     * 给定发射点与落点直接求解，不依赖射手实体（用于弹跳等二次发射）。
     */
    public static RangedLaunch resolve(Vec3 launchPoint, Vec3 aimPoint, RangedAttackProfile profile) {
        if (profile.trajectory() != TrajectoryMode.BALLISTIC) {
            throw new IllegalStateException("Point-to-point launch requires a BALLISTIC profile");
        }
        RangedAttackProfile.BallisticParameters ballistic = profile.ballistic();
        if (ballistic.constraint() instanceof BallisticConstraint.FixedVelocity fixed) {
            Vec3 horizontal = horizontalDirection(launchPoint, aimPoint);
            Vec3 velocity = BallisticsUtils.velocityForSpeedAndPitch(horizontal, fixed.speed(), fixed.pitchRadians());
            return new RangedLaunch(launchPoint, aimPoint, velocity, 0.0D, TrajectoryMode.BALLISTIC);
        }
        BallisticSolution solution = solveBallistic(launchPoint, aimPoint, ballistic);
        return new RangedLaunch(launchPoint, aimPoint, solution.velocity(), solution.flightTicks(),
                TrajectoryMode.BALLISTIC);
    }

    public static RangedLaunch launch(LivingEntity shooter, LivingEntity target, RangedAttackProfile profile,
                                      Vec3 targetMotion, Consumer<RangedLaunch> delivery) {
        RangedLaunch launch = resolve(shooter, target, profile, targetMotion);
        delivery.accept(launch);
        return launch;
    }

    public static RangedLaunch launch(LivingEntity shooter, LivingEntity target, RangedAttackProfile profile,
                                      Consumer<RangedLaunch> delivery) {
        return launch(shooter, target, profile, Vec3.ZERO, delivery);
    }

    public static <T extends Projectile> T fireProjectile(Level level, LivingEntity shooter, LivingEntity target,
                                                          RangedAttackProfile profile, ProjectileFactory<T> factory) {
        return fireProjectile(level, shooter, target, profile, Vec3.ZERO, factory);
    }

    public static <T extends Projectile> T fireProjectile(Level level, LivingEntity shooter, LivingEntity target,
                                                          RangedAttackProfile profile, Vec3 targetMotion,
                                                          ProjectileFactory<T> factory) {
        RangedLaunch launch = resolve(shooter, target, profile, targetMotion);
        T projectile = factory.create(level, shooter, launch);
        if (projectile == null) {
            return null;
        }
        projectile.setPos(launch.launchPoint());
        projectile.setOwner(shooter);
        level.addFreshEntity(projectile);
        return projectile;
    }

    /** 按解算结果设置弹体的初速度与朝向（对应原版 {@code Projectile#shoot} 语义）。 */
    public static void applyShootVelocity(Projectile projectile, RangedLaunch launch) {
        Vec3 velocity = launch.velocity();
        double speed = velocity.length();
        if (speed > 1.0E-6D) {
            projectile.shoot(velocity.x, velocity.y, velocity.z, (float) speed, 0.0F);
        }
    }

    private static RangedLaunch resolveBallistic(LivingEntity shooter, LivingEntity target,
                                                 RangedAttackProfile profile, Vec3 launchPoint,
                                                 Vec3 targetMotion) {
        RangedAttackProfile.BallisticParameters ballistic = profile.ballistic();
        BallisticConstraint constraint = ballistic.constraint();

        if (constraint instanceof BallisticConstraint.FixedVelocity fixed) {
            Vec3 aimPoint = aimPoint(shooter, target, profile, Vec3.ZERO, 0.0D);
            Vec3 horizontal = horizontalDirection(launchPoint, aimPoint);
            Vec3 velocity = BallisticsUtils.velocityForSpeedAndPitch(horizontal, fixed.speed(), fixed.pitchRadians());
            return new RangedLaunch(launchPoint, aimPoint, velocity, 0.0D, TrajectoryMode.BALLISTIC);
        }

        Vec3 limitedLead = BallisticsUtils.limitLead(targetMotion, ballistic.maxLeadSpeed());

        if (profile.aimMode() == AimMode.LEAD_BY_FLIGHT) {
            if (constraint instanceof BallisticConstraint.ArcHeuristic arc) {
                double ticks = arc.minFlightTicks();
                for (int i = 0; i < ballistic.predictionIterations(); i++) {
                    Vec3 aimPoint = aimPoint(shooter, target, profile, limitedLead, ticks);
                    ticks = arcTicks(launchPoint, aimPoint, arc, ballistic.physics());
                }
                Vec3 aimPoint = aimPoint(shooter, target, profile, limitedLead, ticks);
                Vec3 velocity = BallisticsUtils.solveVelocityForTime(launchPoint, aimPoint, ticks,
                        ballistic.physics());
                return new RangedLaunch(launchPoint, aimPoint, velocity, ticks, TrajectoryMode.BALLISTIC);
            }

            double ticks = initialFlightTicks(constraint);
            for (int i = 0; i < ballistic.predictionIterations(); i++) {
                Vec3 aimPoint = aimPoint(shooter, target, profile, limitedLead, ticks);
                BallisticSolution solution = solveBallistic(launchPoint, aimPoint, ballistic);
                double next = solution.flightTicks();
                if (Math.abs(next - ticks) < 1.0E-4D) {
                    ticks = next;
                    break;
                }
                ticks = next;
            }
            Vec3 aimPoint = aimPoint(shooter, target, profile, limitedLead, ticks);
            BallisticSolution solution = solveBallistic(launchPoint, aimPoint, ballistic);
            return new RangedLaunch(launchPoint, aimPoint, solution.velocity(), solution.flightTicks(),
                    TrajectoryMode.BALLISTIC);
        }

        Vec3 aimPoint = aimPoint(shooter, target, profile, Vec3.ZERO, 0.0D);
        BallisticSolution solution = solveBallistic(launchPoint, aimPoint, ballistic);
        return new RangedLaunch(launchPoint, aimPoint, solution.velocity(), solution.flightTicks(),
                TrajectoryMode.BALLISTIC);
    }

    private static BallisticSolution solveBallistic(Vec3 launchPoint, Vec3 aimPoint,
                                                    RangedAttackProfile.BallisticParameters ballistic) {
        BallisticConstraint constraint = ballistic.constraint();
        BallisticPhysics physics = ballistic.physics();
        if (constraint instanceof BallisticConstraint.ArcHeuristic arc) {
            double ticks = arcTicks(launchPoint, aimPoint, arc, physics);
            return new BallisticSolution(
                    BallisticsUtils.solveVelocityForTime(launchPoint, aimPoint, ticks, physics), ticks);
        }
        if (constraint instanceof BallisticConstraint.FixedFlightTime fixedTime) {
            double ticks = fixedTime.flightTicks();
            return new BallisticSolution(
                    BallisticsUtils.solveVelocityForTime(launchPoint, aimPoint, ticks, physics), ticks);
        }
        if (constraint instanceof BallisticConstraint.FixedSpeed fixedSpeed) {
            try {
                return BallisticsUtils.solveFixedSpeed(launchPoint, aimPoint, fixedSpeed.speed(), physics,
                        fixedSpeed.minFlightTicks(), fixedSpeed.maxFlightTicks(), fixedSpeed.highArc());
            } catch (IllegalStateException noExactSolution) {
                // 目标太近/太远时固定速度在允许的 tick 范围内没有精确解。
                // 退而选择最接近该速度的弹道，避免抛异常导致服务端崩溃。
                return BallisticsUtils.solveFixedSpeedClosest(launchPoint, aimPoint, fixedSpeed.speed(), physics,
                        fixedSpeed.minFlightTicks(), fixedSpeed.maxFlightTicks());
            }
        }
        if (constraint instanceof BallisticConstraint.FixedPitch fixedPitch) {
            return BallisticsUtils.solveFixedPitch(launchPoint, aimPoint, fixedPitch.pitchRadians(), physics,
                    fixedPitch.minFlightTicks(), fixedPitch.maxFlightTicks(), fixedPitch.highArc());
        }
        throw new IllegalStateException("Unsupported ballistic constraint: " + constraint);
    }

    private static double arcTicks(Vec3 launchPoint, Vec3 aimPoint, BallisticConstraint.ArcHeuristic arc,
                                   BallisticPhysics physics) {
        double dx = aimPoint.x - launchPoint.x;
        double dz = aimPoint.z - launchPoint.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double bySpeed = horizontal / arc.horizontalSpeed();
        double byArc = BallisticsUtils.arcFlightTicks(horizontal, physics.gravity(),
                arc.arcHeightRatio(), arc.arcMinHeight());
        return Math.max(arc.minFlightTicks(), Math.min(arc.maxFlightTicks(), Math.max(bySpeed, byArc)));
    }

    private static double initialFlightTicks(BallisticConstraint constraint) {
        if (constraint instanceof BallisticConstraint.FixedFlightTime fixedTime) {
            return fixedTime.flightTicks();
        }
        if (constraint instanceof BallisticConstraint.ArcHeuristic arc) {
            return arc.minFlightTicks();
        }
        if (constraint instanceof BallisticConstraint.FixedSpeed fixedSpeed) {
            return fixedSpeed.minFlightTicks();
        }
        if (constraint instanceof BallisticConstraint.FixedPitch fixedPitch) {
            return fixedPitch.minFlightTicks();
        }
        return 0.0D;
    }

    private static Vec3 launchPoint(LivingEntity shooter, RangedAttackProfile.LaunchPoint point) {
        Vec3 look = shooter.getLookAngle();
        double x = shooter.getX() + look.x * point.forwardOffset();
        double z = shooter.getZ() + look.z * point.forwardOffset();
        double y = (point.eyeHeight() ? shooter.getEyeY() : shooter.getY()) + point.verticalOffset();
        return new Vec3(x, y, z);
    }

    private static Vec3 aimPoint(LivingEntity shooter, LivingEntity target, RangedAttackProfile profile,
                                 Vec3 leadMotion, double flightTicks) {
        Vec3 base = switch (profile.aimMode()) {
            case CURRENT -> target.position();
            case LEAD_ONE_TICK -> target.position().add(target.getDeltaMovement());
            case LEAD_BY_FLIGHT -> target.position().add(leadMotion.scale(flightTicks));
        };
        double lift = profile.aimDistanceLiftPerDistanceSquared() * shooter.distanceToSqr(target);
        return base.add(0.0D, profile.aimHeight() + lift, 0.0D);
    }

    private static Vec3 horizontalDirection(Vec3 launchPoint, Vec3 aimPoint) {
        double dx = aimPoint.x - launchPoint.x;
        double dz = aimPoint.z - launchPoint.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 1.0E-6D) {
            throw new IllegalStateException("Fixed velocity requires a horizontal target direction");
        }
        return new Vec3(dx / horizontal, 0.0D, dz / horizontal);
    }

    private static double speed(LivingEntity shooter, RangedAttackProfile profile) {
        double min = profile.minSpeed();
        double max = profile.maxSpeed();
        if (max <= min) {
            return min;
        }
        return min + (max - min) * shooter.getRandom().nextFloat();
    }
}
