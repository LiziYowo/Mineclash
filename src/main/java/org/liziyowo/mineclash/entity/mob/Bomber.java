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
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.entity.projectile.SkeletonBomb;


public class Bomber extends ClashMob {

    /** 攻击范围（格）。 */
    public static final double ATTACK_RANGE = 9.0D;
    /** 觉醒后炸弹可弹跳的次数。 */
    private static final int EVOLVED_BOUNCES = 2;
    /** 目标位移采样的平滑系数：越大越平滑，两采样点之间目标恰好走过一个游戏刻。 */
    private static final double MOTION_SMOOTHING = 0.6D;

    /** 上一次采样到的目标，用于判断目标是否刚切换。 */
    @Nullable
    private LivingEntity trackedTarget;
    private double lastTargetX;
    private double lastTargetZ;
    /** 上一次采样发生在哪个游戏刻：额外的 AI tick 不推进 {@code tickCount}，用它去重。 */
    private int lastSampleTick = -1;
    private double targetMotionX;
    private double targetMotionZ;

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
        SkeletonBomb bomb = new SkeletonBomb(this.level(), this,
                this.getAttributeValue(Attributes.ATTACK_DAMAGE),
                this.evolved() ? EVOLVED_BOUNCES : 0);
        bomb.setSplashRadius(SkeletonBomb.SPLASH_RADIUS);
        bomb.throwAt(target, this.getTargetMotion());
        this.level().addFreshEntity(bomb);
        this.playSound(CRSoundEvents.BOMBER_ATTACK.get(), 1.0F, 1.0F);
    }

    private void sampleTargetMotion(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) {
            this.trackedTarget = null;
            this.targetMotionX = 0.0D;
            this.targetMotionZ = 0.0D;
            return;
        }
        double x = target.getX();
        double z = target.getZ();
        if (this.trackedTarget != target) {
            this.trackedTarget = target;
            this.targetMotionX = 0.0D;
            this.targetMotionZ = 0.0D;
        } else {
            this.targetMotionX = this.targetMotionX * MOTION_SMOOTHING + (x - this.lastTargetX) * (1.0D - MOTION_SMOOTHING);
            this.targetMotionZ = this.targetMotionZ * MOTION_SMOOTHING + (z - this.lastTargetZ) * (1.0D - MOTION_SMOOTHING);
        }
        this.lastTargetX = x;
        this.lastTargetZ = z;
    }

    /** 目标每 tick 的水平位移（格）。 */
    public Vec3 getTargetMotion() {
        return new Vec3(this.targetMotionX, 0.0D, this.targetMotionZ);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.lastSampleTick != this.tickCount) {
            this.lastSampleTick = this.tickCount;
            this.sampleTargetMotion(this.getTarget());
        }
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
