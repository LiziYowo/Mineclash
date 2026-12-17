package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.api.TroopStats;
import org.liziyowo.mineclash.util.MobUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;

import java.util.List;

public class RoyalRecruits extends ClashMeleeMob implements HealthLayerHost {
    private static final RawAnimation CHARGE_ANIMATION = RawAnimation.begin().thenLoop("charge");

    private static final RawAnimation SHIELD_BREAK = RawAnimation.begin()
            .then("break", Animation.LoopType.PLAY_ONCE).thenLoop("broken");

    /*
    https://clashroyale.fandom.com/wiki/Royal_Recruits
    https://clashroyale.fandom.com/wiki/Royal_Recruits/Evolution
    */

    private static final float DEFAULT_SHIELD_HEALTH = (float) TroopStats.RECRUIT.shield();
    private static final AttributeModifier SHIELD_MODIFIER = new AttributeModifier(ResourceLocation.withDefaultNamespace("shield"), -0.5, AttributeModifier.Operation.ADD_VALUE);
    private static final AttributeModifier CHARGE_MODIFIER = new AttributeModifier(ResourceLocation.withDefaultNamespace("charge"), 0.8, AttributeModifier.Operation.ADD_VALUE);
    private static final EntityDataAccessor<Float> SHIELD_HEALTH = SynchedEntityData.defineId(RoyalRecruits.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(RoyalRecruits.class, EntityDataSerializers.BOOLEAN);
    private static final int CHARGE_PREPARE_TICKS = 30;
    public int preChargeTicks = 0;

    private final HealthLayer shieldLayer = SimpleHealthLayer.shield(
            this::getShieldHealth,
            this::setShieldHealth,
            () -> !this.isShieldBroken(),
            () -> true,
            HealthLayers::defaultCanBlock,
            this::onShieldBlock,
            this::onShieldBreak
    );
    private final List<HealthLayer> healthLayers = List.of(shieldLayer);

    public RoyalRecruits(EntityType<? extends RoyalRecruits> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, TroopStats.RECRUIT.health())
                .add(Attributes.ATTACK_DAMAGE, TroopStats.RECRUIT.damage())
                .add(Attributes.MOVEMENT_SPEED, 0.20D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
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
        super.registerGoals();
        goalSelector.addGoal(0,new GenericAttackGoal<>(this,1.6D,0,8,8,1.8D){
            @Override
            public boolean canUse() {
                return super.canUse() && mob.isCharging();
            }

            @Override
            public boolean canContinueToUse() {
                return isPostAttack() || mob.isCharging();
            }

            @Override
            protected void performAttack(LivingEntity target) {
                if (mob.doHurtTarget(target)){
                    onSuccessfulAttack();
                }
                if (!mob.isCharging()) preChargeTicks = 0;
            }
        });
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("ShieldHealth", entityData.get(SHIELD_HEALTH));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("ShieldHealth")) entityData.set(SHIELD_HEALTH,compound.getFloat("ShieldHealth"));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD_HEALTH, DEFAULT_SHIELD_HEALTH);
        builder.define(CHARGING, false);
    }

    @Override
    protected int getPreAttackTicks() {
        return 10;
    }

    @Override
    protected int getPostAttackTicks() {
        return 8;
    }

    @Override
    protected double getAttackRange() {
        return 1.6D;
    }

    @Override
    protected float getDamageMultiplier() {
        float f = super.getDamageMultiplier();
        if (this.isCharging()){f*=2.0f;}
        return f;
    }

    @Override
    protected DamageSource getSource() {
        if (this.isCharging()){
            return super.getSource();
        }
        return CRDamageSources.mediumAttack(this);
    }

    @Override
    protected void onSuccessfulAttack() {
        if (this.isCharging()){
            this.entityData.set(CHARGING, false);
            this.getAttribute(Attributes.STEP_HEIGHT).removeModifier(CHARGE_MODIFIER);
        }
        super.onSuccessfulAttack();
    }

    @Override
    public float layerCapacity(HealthLayer layer) {
        return layer == shieldLayer ? DEFAULT_SHIELD_HEALTH : 0;
    }

    public float getShieldHealth() {
        return entityData.get(SHIELD_HEALTH);
    }

    public void setShieldHealth(float amount){
        entityData.set(SHIELD_HEALTH, amount);
    }

    public void onShieldBlock(DamageSource source) {
        playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F+random.nextFloat()*0.4F);
    }

    public void onShieldBreak(DamageSource source) {
        this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).addPermanentModifier(SHIELD_MODIFIER);
        playSound(CRSoundEvents.RECRUITS_SHIELD_BREAK.get());
    }

    @Override
    public List<HealthLayer> healthLayers() {
        return healthLayers;
    }

    public boolean isShieldBroken() {
        return getShieldHealth() <= 0 || isDeadOrDying();
    }

    private boolean canCharge() {
        return preChargeTicks >= CHARGE_PREPARE_TICKS && evolved();
    }

    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    @Override
    public void tick() {
        if (isShieldBroken() && evolved()){
            if (getTarget() != null && MobUtils.isMoving(this) && !this.isCharging()){
                if (preChargeTicks++ >= CHARGE_PREPARE_TICKS){
                    this.entityData.set(CHARGING, true);
                    this.preChargeTicks = 0;
                    this.getAttribute(Attributes.STEP_HEIGHT).addTransientModifier(CHARGE_MODIFIER);
                    this.playSound(CRSoundEvents.RECRUITS_CHARGE.get(),1.0F,1.0F);
                }
            } else if (preChargeTicks > 0) {
                preChargeTicks--;
            }

        }
        if (this.hasEffect(CREffects.STUN)){
            this.entityData.set(CHARGING, false);
            this.preChargeTicks = 0;
            this.setDeltaMovement(Vec3.ZERO);
            this.getAttribute(Attributes.STEP_HEIGHT).removeModifier(CHARGE_MODIFIER);
        }
        if(level().isClientSide() && isCharging()){
            double x = getRandomX(0.8) ;
            double y = getRandomY();
            double z = getRandomZ(0.8) ;
            level().addParticle(ParticleTypes.ANGRY_VILLAGER,x,y,z,0, random.nextDouble(),0);
        }
        super.tick();
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.RECRUIT_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return this.isCharging() ? SoundEvents.ANVIL_LAND : CRSoundEvents.KNIGHT_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.KNIGHT_STEP.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "shield",  this::shieldController));
    }

    @Override
    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (state.isMoving() && isCharging()) return state.setAndContinue(CHARGE_ANIMATION);
        return super.mainController(state);
    }

    private <T extends GeoAnimatable> PlayState shieldController(AnimationState<T> state) {
        return isShieldBroken() ? state.setAndContinue(SHIELD_BREAK) : PlayState.STOP;
    }
}
