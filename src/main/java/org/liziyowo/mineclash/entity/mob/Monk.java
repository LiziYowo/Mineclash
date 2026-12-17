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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.MonkHand;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;

import java.util.EnumSet;

public class Monk extends ClashMob {
    private static final RawAnimation SKILL_IDLE = RawAnimation.begin().thenLoop("idle_skill");
    private static final RawAnimation[] COMBO_WALKS = comboLoops("walk");
    private static final RawAnimation[] COMBO_IDLES = comboLoops("idle");

    private static RawAnimation[] comboLoops(String name) {
        return new RawAnimation[] {
                RawAnimation.begin().thenLoop(name + 1),
                RawAnimation.begin().thenLoop(name + 2),
                RawAnimation.begin().thenLoop(name + 3)
        };
    }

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

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 90.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.20D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.HERO;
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
        goalSelector.addGoal(1, new GenericAttackGoal<>(this,1.2D,4,6,6,1.2D){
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKILL_ACTIVE, false);
        builder.define(COMBO, 0);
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
        return Math.floorMod(this.getEntityData().get(COMBO), 3) + 1;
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
                projectile.setDeltaMovement(causing.getDeltaMovement().scale(-1));
                projectile.setOwner(this);
                return false;
            }
            amount *= this.SKILL_DAMAGE_MODIFIER;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)){
            this.projectileHurtCounts++;
        }
        return super.hurt(source, amount);
    }

    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        ProjectileDeflection REVERSE = (p_352838_, p_352839_, p_352840_) -> {
            p_352838_.setDeltaMovement(p_352838_.getDeltaMovement().scale(-0.8f));
            p_352838_.setYRot(p_352838_.getYRot()+180.0f);
            p_352838_.hasImpulse = true;
            p_352839_.playSound(CRSoundEvents.MONK_REFLECT.get());
            MonkHand hand = new MonkHand(p_352838_.getX(),p_352838_.getY(),p_352838_.getZ(),p_352839_.level());
            hand.setDeltaMovement(p_352838_.getDeltaMovement().scale(0.3f));
            hand.setYRot(p_352838_.getYRot());
            hand.setXRot(p_352838_.getXRot());
            p_352839_.level().addFreshEntity(hand);
        };
        if (this.isSkillActive() && !this.isAlliedTo(projectile.getOwner())){
            return REVERSE;
        }
        return super.deflection(projectile);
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
    protected void configureMain(AnimationController<ClashMob> main) {
        main.triggerableAnim("skill_start", RawAnimation.begin().thenPlay("skill_start"));
        main.triggerableAnim("skill_out", RawAnimation.begin().thenPlay("skill_out"));
    }

    @Override
    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (isSkillActive()) return state.setAndContinue(SKILL_IDLE);
        RawAnimation[] loops = state.isMoving() ? COMBO_WALKS : COMBO_IDLES;
        return state.setAndContinue(loops[getCombo() - 1]);
    }

    @Override
    protected void configureAttack(AnimationController<ClashMob> attack) {
        for (int i = 1; i <= 3; i++) {
            String name = "attack" + i;
            attack.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
    }
}
