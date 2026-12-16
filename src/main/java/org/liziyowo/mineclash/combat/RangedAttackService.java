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
        TrajectoryMode mode = profile.trajectory();
        Vec3 launchPoint = launchPoint(shooter, profile.launchPoint());

        if (mode == TrajectoryMode.HOMING) {
            Vec3 aimPoint = aimPoint(shooter, target, profile, Vec3.ZERO, 0.0D);
            Vec3 direction = aimPoint.subtract(launchPoint);
            Vec3 velocity = new Vec3(0.0D, profile.homingVerticalSpeed(), 0.0D);
            if (direction.lengthSqr() > 1.0E-8D) {
                direction = direction.normalize();
                velocity = new Vec3(
                        direction.x * profile.homingHorizontalSpeed(),
                        profile.homingVerticalSpeed(),
                        direction.z * profile.homingHorizontalSpeed()
                );
            }
            return new RangedLaunch(launchPoint, aimPoint, velocity, 0.0D, mode);
        }

        if (mode == TrajectoryMode.BALLISTIC) {
            RangedAttackProfile.BallisticParameters ballistic = profile.ballistic();
            Vec3 limitedLead = BallisticsUtils.limitLead(targetMotion, ballistic.maxLeadSpeed());
            double flightTicks = estimateFlightTicks(target, profile, launchPoint, limitedLead);
            Vec3 aimPoint = aimPoint(shooter, target, profile, limitedLead, flightTicks);
            Vec3 velocity = BallisticsUtils.solveBallisticVelocity(launchPoint, aimPoint, flightTicks,
                    ballistic.gravity(), ballistic.airResistance());
            return new RangedLaunch(launchPoint, aimPoint, velocity, flightTicks, mode);
        }

        if (mode == TrajectoryMode.HITSCAN) {
            return new RangedLaunch(launchPoint, aimPoint(shooter, target, profile, Vec3.ZERO, 0.0D),
                    Vec3.ZERO, 0.0D, mode);
        }

        double speed = speed(shooter, profile);
        Vec3 aimPoint = aimPoint(shooter, target, profile, targetMotion, 0.0D);
        Vec3 direction = aimPoint.subtract(launchPoint);
        Vec3 velocity = direction.lengthSqr() > 1.0E-12D ? direction.normalize().scale(speed) : Vec3.ZERO;
        return new RangedLaunch(launchPoint, aimPoint, velocity, 0.0D, mode);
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

    private static double speed(LivingEntity shooter, RangedAttackProfile profile) {
        double min = profile.minSpeed();
        double max = profile.maxSpeed();
        if (max <= min) {
            return min;
        }
        return min + (max - min) * shooter.getRandom().nextFloat();
    }

    private static double estimateFlightTicks(LivingEntity target, RangedAttackProfile profile,
                                              Vec3 launchPoint, Vec3 limitedLead) {
        RangedAttackProfile.BallisticParameters ballistic = profile.ballistic();
        double ticks = ballistic.minFlightTicks();
        boolean leadsByFlight = profile.aimMode() == AimMode.LEAD_BY_FLIGHT;
        for (int i = 0; i < ballistic.predictionIterations(); i++) {
            double dx = target.getX() + (leadsByFlight ? limitedLead.x * ticks : 0.0D) - launchPoint.x;
            double dz = target.getZ() + (leadsByFlight ? limitedLead.z * ticks : 0.0D) - launchPoint.z;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            double bySpeed = horizontal / ballistic.horizontalSpeed();
            double byArc = BallisticsUtils.arcFlightTicks(horizontal, ballistic.gravity(),
                    ballistic.arcHeightRatio(), ballistic.arcMinHeight());
            ticks = Math.max(ballistic.minFlightTicks(),
                    Math.min(ballistic.maxFlightTicks(), Math.max(bySpeed, byArc)));
        }
        return ticks;
    }
}
