package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.BallisticConstraint;
import org.liziyowo.mineclash.combat.BallisticPhysics;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TargetMotionTracker;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.entity.projectile.SkeletonBomb;


public class Bomber extends ClashMob {

    /** 攻击范围（格）。 */
    public static final double ATTACK_RANGE = 9.0D;
    /** 觉醒后炸弹可弹跳的次数。 */
    private static final int EVOLVED_BOUNCES = 2;
    private static final RangedAttackProfile RANGED_PROFILE = RangedAttackProfile.builder(TrajectoryMode.BALLISTIC)
            .launchPoint(RangedAttackProfile.LaunchPoint.eye(0.0D, -0.1D))
            .aim(AimMode.LEAD_BY_FLIGHT, -0.1D)
            .ballistic(new RangedAttackProfile.BallisticParameters(
                    BallisticPhysics.projectile(SkeletonBomb.THROW_GRAVITY, SkeletonBomb.AIR_RESISTANCE),
                    new BallisticConstraint.ArcHeuristic(0.62D, 0.22D, 0.9D, 10.0D, 30.0D),
                    0.5D,
                    4
            ))
            .build();

    private final TargetMotionTracker targetMotionTracker = new TargetMotionTracker();

    public Bomber(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 12.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 8.5D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.COMMON;
    }

    @Override
    public boolean evolvable() {
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new GenericAttackGoal<>(this, ATTACK_RANGE, 4, 16, 16, 1.2D) {
            @Override
            public void onAttackStart() {
                super.onAttackStart();
                mob.triggerAnim("attack", "attack");
            }

            @Override
            protected void performAttack(LivingEntity target) {
                mob.throwBomb(target);
            }
        });
        super.registerGoals();
    }

    public void throwBomb(LivingEntity target) {
        RangedAttackService.fireProjectile(this.level(), this, target, RANGED_PROFILE,
                this.targetMotionTracker.getMotion(),
                (level, shooter, launch) -> {
                    SkeletonBomb bomb = new SkeletonBomb(level, shooter,
                            shooter.getAttributeValue(Attributes.ATTACK_DAMAGE),
                            this.evolved() ? EVOLVED_BOUNCES : 0);
                    bomb.setSplashRadius(SkeletonBomb.SPLASH_RADIUS);
                    bomb.setPos(launch.launchPoint());
                    bomb.launch(launch.velocity(), launch.aimPoint(), launch.flightTicks());
                    return bomb;
                });
        this.playSound(CRSoundEvents.BOMBER_ATTACK.get(), 1.0F, 1.0F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.targetMotionTracker.sample(this.getTarget(), this.tickCount);
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.BOMBER_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return null;
    }

    @Override
    protected SoundEvent getStepSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_BOMBER_STEP.get() : CRSoundEvents.BOMBER_STEP.get();
    }
}
