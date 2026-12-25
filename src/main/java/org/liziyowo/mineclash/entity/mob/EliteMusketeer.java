package org.liziyowo.mineclash.entity.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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
import org.liziyowo.mineclash.entity.projectile.MusketBullet;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.core.object.PlayState;

public class EliteMusketeer extends ClashMob {
    /**
     * <a href="https://clashroyale.fandom.com/wiki/Three_Musketeers">...</a>
     */
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Integer> MUSKETEER_TYPE = SynchedEntityData.defineId(EliteMusketeer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PREPARED = SynchedEntityData.defineId(EliteMusketeer.class, EntityDataSerializers.BOOLEAN);
    private final TargetMotionTracker targetMotionTracker = new TargetMotionTracker();

    public EliteMusketeer(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(MUSKETEER_TYPE,0);
        this.entityData.define(PREPARED, false);
        super.defineSynchedData();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("MusketeerType",this.getMusketeerType());
        super.addAdditionalSaveData(compound);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        this.setMusketeerType(compound.getInt("MusketeerType"));
        super.readAdditionalSaveData(compound);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0,new GenericAttackGoal<>(this,2.0D,this.getBbHeight() * 0.75D,10,8,8,0D){
            @Override
            public boolean canUse() {
                if (mob.getTarget() == null) {
                    return false;
                }
                return canPerformAttack(mob.getTarget()) && super.canUse();
            }

            @Override
            protected void performAttack(LivingEntity target) {
                mob.doHurtTarget(target);
            }

            @Override
            public void onAttackStart() {
                mob.triggerAnim("attack","attack");
            }
        });
        goalSelector.addGoal(1,new GenericAttackGoal<>(this, this::interactionRange, this::interactionRange,
                10, 8, 8, 1.2D){
            @Override
            protected void performAttack(LivingEntity target) {
                mob.triggerAnim("attack","fire");
                mob.performRangedAttack(target,0);
            }
            @Override
            public void onAttackStart() {
                mob.playSound(CRSoundEvents.MUSKET_RELOAD.get(),1.0f,1.0f);
                if (!mob.isPrepared()){
                    mob.triggerAnim("attack","prepare");
                    mob.prepare(true);
                }
            }
        });
        goalSelector.addGoal(3,new RandomStrollGoal(this,1.0D));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(3,new RandomLookAroundGoal(this));
        targetSelector.addGoal(0, new HurtByTargetGoal(this));
        super.registerGoals();
    }

    @Override
    public void tick() {
        if (level().isClientSide){
            if (random.nextFloat()<0.01f) this.triggerAnim("eyes","blink");
        }
        super.tick();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.targetMotionTracker.sample(this.getTarget(), this.tickCount);
    }

    @Override
    protected int customDeathTime() {
        return 30;
    }

    public void performRangedAttack(LivingEntity target, float velocity) {
        double speed = 1.5D + this.random.nextDouble() * 1.0D;
        RangedAttackProfile profile = RangedAttackProfile.builder(TrajectoryMode.BALLISTIC)
                // 枪口在模型中的高度约为身高的一半，水平方向上位于身前约 3/4 身高处。
                .launchPoint(RangedAttackProfile.LaunchPoint.feet(
                        this.getBbHeight() * 0.75D, this.getBbHeight() * 0.5D))
                .aim(AimMode.LEAD_BY_FLIGHT, target.getBbHeight() * 0.8D)
                .ballistic(new RangedAttackProfile.BallisticParameters(
                        BallisticPhysics.projectile(0.03D, 0.99D),
                        new BallisticConstraint.FixedSpeed(speed, false, 1.0D, 60.0D),
                        0.5D,
                        4
                ))
                .build();
        RangedAttackService.fireProjectile(this.level(), this, target, profile,
                this.targetMotionTracker.getMotion(),
                (level, shooter, launch) -> {
                    MusketBullet bullet = new MusketBullet(shooter, level);
                    bullet.setBaseDamage((float) shooter.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.64F);
                    RangedAttackService.applyShootVelocity(bullet, launch);
                    return bullet;
                });
        this.playSound(CRSoundEvents.THREE_MUSKETEERS_FIRE.get(), 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData, @Nullable CompoundTag dataTag) {
        if (random.nextFloat() < 0.01F) {
            this.setMusketeerType(91);
        }
        else{
            this.setMusketeerType(random.nextInt(3));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData, dataTag);
    }

    @Override
    public Component getTypeName() {
        return getMusketeerType() == 91 ? Component.translatable("entity.mineclash.yangxvkun_musketeer") : super.getTypeName();
    }

    public int getMusketeerType() {
        return entityData.get(MUSKETEER_TYPE);
    }

    public void setMusketeerType(int type) {
        entityData.set(MUSKETEER_TYPE,type);
    }

    public boolean isPrepared(){
        return entityData.get(PREPARED);
    }

    public void prepare(Boolean prepared){entityData.set(PREPARED,prepared);}

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.THREE_MUSKETEERS_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return null;
    }

    @Override
    protected SoundEvent getStepSound() {
        return null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this,"main",5,this::mainController));
        controllers.add(new AnimationController<>(this,"attack",this::attackController));
        controllers.add(new AnimationController<>(this,"eyes",5,this::eyesController));
    }

    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (state.isMoving()) {
            state.setAnimation(RawAnimation.begin().thenLoop("walk"));
        }
        else  {
            if (this.isPrepared()) {
                state.setAnimation(RawAnimation.begin().thenLoop("fireidle"));
            }
            else {
                state.setAnimation(RawAnimation.begin().thenLoop("idle"));
            }
        }
        state.getController().triggerableAnim("death",RawAnimation.begin().thenPlayAndHold("death"));
        return PlayState.CONTINUE;
    }

    protected <T extends GeoAnimatable> PlayState attackController (AnimationState<T> state) {
        state.getController().setAnimationSpeed(2.0d);
        state.getController().triggerableAnim("prepare",RawAnimation.begin().thenPlay("startattack"));
        state.getController().triggerableAnim("attack",RawAnimation.begin().thenPlay("attack"));
        state.getController().triggerableAnim("fire",RawAnimation.begin().thenPlay("fire"));
        return PlayState.STOP;
    }

    private <T extends EliteMusketeer> PlayState eyesController (AnimationState<T> state) {
        state.getController().triggerableAnim("blink",RawAnimation.begin().thenPlay("blink"));
        return PlayState.STOP;
    }
}
