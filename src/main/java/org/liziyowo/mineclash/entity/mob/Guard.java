package org.liziyowo.mineclash.entity.mob;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.HealthLayerType;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;

public class Guard extends AbstractClashSkeleton implements HealthLayerHooks {

    private static final AttributeModifier SHIELD_MODIFIER = new AttributeModifier(ResourceLocation.withDefaultNamespace("shield"), 0.5, AttributeModifier.Operation.ADD_VALUE);

    public Guard(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getPostAttackTicks() {
        return 5;
    }

    @Override
    public void tick() {
        super.tick();
        AttributeInstance knockback = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (HealthLayers.hasLayer(this, HealthLayerType.SHIELD)){
            knockback.addOrUpdateTransientModifier(SHIELD_MODIFIER);
        }else {
            knockback.removeModifier(SHIELD_MODIFIER);
        }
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
        if (!HealthLayers.hasLayer(this, HealthLayerType.SHIELD)){
            state.setAnimation(RawAnimation.begin().then("shield.break", Animation.LoopType.PLAY_ONCE).thenLoop("shield.broken"));
        }
        return PlayState.CONTINUE;
    }
}
