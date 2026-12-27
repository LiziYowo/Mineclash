package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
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

    /** 觉醒后炸弹可弹跳的次数。 */
    private static final int EVOLVED_BOUNCES = 2;

    private final TargetMotionTracker targetMotionTracker = new TargetMotionTracker();

    public Bomber(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new GenericAttackGoal<>(this, this::interactionRange,
                () -> this.getBbHeight() * 0.75D, 4, 16, 16, 1.2D) {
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
        RangedAttackProfile profile = RangedAttackProfile.builder(TrajectoryMode.BALLISTIC)
                // 投掷手在举过头顶时约位于 0.8 倍身高高度，身前约 1/4 身高处。
                .launchPoint(RangedAttackProfile.LaunchPoint.feet(
                        this.getBbHeight() * 0.25D, this.getBbHeight() * 0.8D))
                // 炸弹只会在命中方块时爆炸并会穿过实体，因此仍瞄准目标脚底（地面），
                // 若瞄准 0.6 倍身高会飞过目标后才落地，反而容易炸空。
                .aim(AimMode.LEAD_BY_FLIGHT, 0.0D)
                .ballistic(new RangedAttackProfile.BallisticParameters(
                        BallisticPhysics.projectile(SkeletonBomb.THROW_GRAVITY, SkeletonBomb.AIR_RESISTANCE),
                        new BallisticConstraint.ArcHeuristic(0.62D, 0.22D, 0.9D, 10.0D, 30.0D),
                        0.5D,
                        4
                ))
                .build();
        RangedAttackService.fireProjectile(this.level(), this, target, profile,
                this.targetMotionTracker.getMotion(),
                (level, shooter, launch) -> {
                    SkeletonBomb bomb = new SkeletonBomb(level, shooter,
                            shooter.getAttributeValue(Attributes.ATTACK_DAMAGE),
                            this.evolved() ? EVOLVED_BOUNCES : 0);
                    bomb.setSplashRadius(SkeletonBomb.SPLASH_RADIUS);
                    bomb.setTargetHalfHeight(this.getBbHeight() * 0.75D);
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
