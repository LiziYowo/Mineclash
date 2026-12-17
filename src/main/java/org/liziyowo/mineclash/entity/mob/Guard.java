package org.liziyowo.mineclash.entity.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRSoundEvents;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;

public class Guard extends AbstractClashSkeleton implements ShieldedMob{
    private static final RawAnimation SHIELD_BREAK = RawAnimation.begin()
            .then("shield.break", Animation.LoopType.PLAY_ONCE).thenLoop("shield.broken");

    private static final float DEFAULT_SHIELD_HEALTH = 10.0F;

    private static final AttributeModifier SHIELD_MODIFIER = new AttributeModifier(ResourceLocation.withDefaultNamespace("shield"), 0.5, AttributeModifier.Operation.ADD_VALUE);

    private static final EntityDataAccessor<Float> SHIELD_HEALTH = SynchedEntityData.defineId(Guard.class, EntityDataSerializers.FLOAT);

    public Guard(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractClashSkeleton.createSkeletonAttributes()
                .add(Attributes.ATTACK_DAMAGE, 4.5D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.EPIC;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD_HEALTH,DEFAULT_SHIELD_HEALTH);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("ShieldHealth",this.getShieldHealth());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("ShieldHealth")) this.setShieldHealth(compound.getFloat("ShieldHealth"));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        AttributeInstance knockback = getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback == null || knockback.hasModifier(SHIELD_MODIFIER.id()) == !isShieldBroken()) return;
        if (isShieldBroken()) knockback.removeModifier(SHIELD_MODIFIER);
        else knockback.addTransientModifier(SHIELD_MODIFIER);
    }

    @Override
    protected double getAttackRange() {
        return 1.6D;
    }

    @Override
    protected int getPostAttackTicks() {
        return 5;
    }

    @Override
    public float shieldCapacity() { return DEFAULT_SHIELD_HEALTH; }

    @Override
    public float getShieldHealth() {
        return entityData.get(SHIELD_HEALTH);
    }

    @Override
    public void setShieldHealth(float amount) {
        entityData.set(SHIELD_HEALTH, amount);
    }

    @Override
    public void onShieldBlock(DamageSource source) {
        playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F+random.nextFloat()*0.4F);
    }

    @Override
    public void onShieldBreak(DamageSource source) {
        playSound(CRSoundEvents.GUARD_SHIELD_BREAK.get());
    }

    @Override
    public boolean damagePassOn(DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.GUARD_ATTACK.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.GUARD_STEP.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this,"shield",this::shieldController));
    }

    private <T extends GeoAnimatable> PlayState shieldController(AnimationState<T> state) {
        return isShieldBroken() ? state.setAndContinue(SHIELD_BREAK) : PlayState.STOP;
    }
}
