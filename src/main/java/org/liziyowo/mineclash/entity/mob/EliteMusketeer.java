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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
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
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.entity.projectile.MusketBullet;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class EliteMusketeer extends ClashMob {
    /**
     * <a href="https://clashroyale.fandom.com/wiki/Three_Musketeers">...</a>
     */
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Integer> MUSKETEER_TYPE = SynchedEntityData.defineId(EliteMusketeer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PREPARED = SynchedEntityData.defineId(EliteMusketeer.class, EntityDataSerializers.BOOLEAN);
    private static final RangedAttackProfile RANGED_PROFILE = RangedAttackProfile.builder(TrajectoryMode.STRAIGHT)
            .launchPoint(RangedAttackProfile.LaunchPoint.feet(1.0D, 0.5D))
            .aim(AimMode.CURRENT, 0.5D)
            .speedRange(1.5D, 2.5D)
            .build();

    public EliteMusketeer(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,35.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.20D)
                .add(Attributes.ATTACK_DAMAGE,12.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE,0.5D)
                .add(Attributes.FOLLOW_RANGE,64.0D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.EPIC;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MUSKETEER_TYPE,0);
        builder.define(PREPARED, false);
        super.defineSynchedData(builder);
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
        goalSelector.addGoal(0,new GenericAttackGoal<>(this,2.0D,10,8,8,0D){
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
        goalSelector.addGoal(1,new GenericAttackGoal<>(this,12.0D,10,8,8,1.2D){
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
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        this.triggerAnim("main","death");
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= 30 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte)60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    public void performRangedAttack(LivingEntity target, float velocity) {
        RangedAttackService.fireProjectile(this.level(), this, target, RANGED_PROFILE,
                (level, shooter, launch) -> {
                    MusketBullet bullet = new MusketBullet(shooter, level);
                    bullet.setBaseDamage((float) shooter.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.64F);
                    RangedAttackService.applyShootVelocity(bullet, launch);
                    return bullet;
                });
        this.playSound(CRSoundEvents.THREE_MUSKETEERS_FIRE.get(), 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        if (random.nextFloat() < 0.01F) {
            this.setMusketeerType(91);
        }
        else{
            this.setMusketeerType(random.nextInt(3));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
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
