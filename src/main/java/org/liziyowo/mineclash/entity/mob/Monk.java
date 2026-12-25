package org.liziyowo.mineclash.entity.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.MonkHand;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.*;

import java.util.EnumSet;
import software.bernie.geckolib.core.object.PlayState;

public class Monk extends ClashMob {
    private static final EntityDataAccessor<Integer> COMBO = SynchedEntityData.defineId(Monk.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SKILL_ACTIVE = SynchedEntityData.defineId(Monk.class, EntityDataSerializers.BOOLEAN);
    private final float COMBO_DAMAGE_MODIFIER = 3.0f;
    private final float SKILL_DAMAGE_MODIFIER = 0.45f;
    private final int SKILL_COOLDOWN = 340;
    private int projectileHurtCounts = 0;
    private int skillCooldown = 0;

    public Monk(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new Goal() {
            @Override
            public EnumSet<Flag> getFlags() {
                return EnumSet.of(Flag.MOVE);
            }

            int castingTicks = 0;
            @Override
            public boolean canUse() {
                int willing = 10 + projectileHurtCounts*10;
                if (skillCooldown > 0) {
                    willing = 0;
                }
                if (projectileHurtCounts > 0) {
                    if (getHealth()/getMaxHealth() < 0.2f){
                        willing *= 5;
                    }
                    else if (getHealth()/getMaxHealth() < 0.5f){
                        willing *= 2;
                    }
                }
                if (getTarget() != null) {
                    willing *= 2;
                }
                return willing>=100;
            }

            @Override
            public boolean canContinueToUse() {
                return castingTicks<120;
            }

            @Override
            public void start() {
                getNavigation().stop();
                castingTicks = 0;
            }

            @Override
            public void stop() {
                skillCooldown = SKILL_COOLDOWN;
                projectileHurtCounts = 0;
            }

            @Override
            public void tick() {
                if (castingTicks++ == 0){
                    triggerAnim("main","skill_start");
                    playSound(CRSoundEvents.MONK_SKILL.get());
                }
                if (castingTicks == 20){
                    entityData.set(SKILL_ACTIVE, true);
                }
                if (castingTicks == 100){
                    entityData.set(SKILL_ACTIVE,false);
                    triggerAnim("main","skill_out");
                }
                if (castingTicks >= 120) {
                    this.stop();
                }
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }
        });
        goalSelector.addGoal(1, new GenericAttackGoal<>(this, this::interactionRange,
                () -> this.getBbHeight() * 0.75D, 4, 6, 6, 1.2D){
            @Override
            public void onAttackStart() {
                mob.triggerAnim("attack","attack"+mob.getCombo());
            }

            @Override
            protected void performAttack(LivingEntity target) {
                boolean combo = false;
                float damage = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
                if (mob.getCombo() == 3){
                    damage *= mob.COMBO_DAMAGE_MODIFIER;
                    combo = true;
                }
                if (target.hurt(damageSources().mobAttack(mob),damage) && combo){
                    Vec3 look = target.position()
                                    .subtract(mob.position())
                                    .normalize();
                    float strength = (float) (1.0f - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)*0.5f);
                    if (strength >= 0.0f){
                        target.setDeltaMovement(
                                look.x * strength,
                                0.4f+random.nextFloat()*0.2f,
                                look.z * strength
                        );
                    }
                }
                mob.playAttackSound();
                mob.entityData.set(COMBO,mob.entityData.get(COMBO)+1);
            }
        });
        super.registerGoals();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKILL_ACTIVE, false);
        this.entityData.define(COMBO, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("SkillCooldown",skillCooldown);
        compound.putInt("Combo",entityData.get(COMBO));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.skillCooldown = compound.getInt("SkillCooldown");
        this.entityData.set(COMBO,compound.getInt("Combo"));
    }

    private int getCombo(){
        return this.getEntityData().get(COMBO) % 3 + 1;
    }

    public boolean isSkillActive(){
        return this.getEntityData().get(SKILL_ACTIVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()){
            if (skillCooldown > 0) {
                skillCooldown--;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity causing = source.getEntity();
        if (this.isSkillActive()){
            if (causing instanceof Projectile projectile){
                if (!this.isAlliedTo(projectile.getOwner())) {
                    this.deflectProjectile(projectile);
                }
                return false;
            }
            amount *= this.SKILL_DAMAGE_MODIFIER;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)){
            this.projectileHurtCounts++;
        }
        return super.hurt(source, amount);
    }

    /**
     * 1.20.1 没有 1.21 的 ProjectileDeflection 回调；把原本 deflection 中的反伤表现
     * 并入受击时的投射物处理，保留击退、音效和 MonkHand 生成。
     */
    private void deflectProjectile(Projectile projectile) {
        projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-0.8f));
        projectile.setYRot(projectile.getYRot() + 180.0f);
        projectile.hasImpulse = true;
        projectile.setOwner(this);
        this.playSound(CRSoundEvents.MONK_REFLECT.get());
        MonkHand hand = new MonkHand(projectile.getX(), projectile.getY(), projectile.getZ(), this.level());
        hand.setDeltaMovement(projectile.getDeltaMovement().scale(0.3f));
        hand.setYRot(projectile.getYRot());
        hand.setXRot(projectile.getXRot());
        this.level().addFreshEntity(hand);
    }

    @Override
    public void push(double x, double y, double z) {
        if (!this.isSkillActive()) {
            super.push(x, y, z);
        }
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.MONK_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return CRSoundEvents.MONK_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return null;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return CRSoundEvents.MONK_DEATH.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this,"main",5,this::mainController));
        controllers.add(new AnimationController<>(this,"attack",this::attackController));
    }

    protected  <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (this.isSkillActive()){
            state.setAnimation(RawAnimation.begin().thenLoop("idle_skill"));
        }else if (state.isMoving()){
            state.setAnimation(RawAnimation.begin().thenLoop("walk"+this.getCombo()));
        } else {
            state.setAnimation(RawAnimation.begin().thenLoop("idle"+this.getCombo()));
        }
        state.getController().triggerableAnim("skill_start",RawAnimation.begin().thenPlay("skill_start"));
        state.getController().triggerableAnim("skill_out",RawAnimation.begin().thenPlay("skill_out"));
        return PlayState.CONTINUE;
    }

    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        for (int i=1;i<=3;i++){
            state.getController().triggerableAnim("attack"+i,RawAnimation.begin().thenPlay("attack"+i));
        }
        return PlayState.STOP;
    }
}
