package org.liziyowo.mineclash.entity.mob;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinitions;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;

public class SkeletonGeneral extends AbstractClashSkeleton implements HealthLayerHooks {
    private static final RawAnimation SHIELD_BREAK = RawAnimation.begin()
            .then("shield.break", Animation.LoopType.PLAY_ONCE).thenLoop("shield.broken");

    private boolean attackAnim = true;

    public SkeletonGeneral(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getPostAttackTicks() {
        return 5;
    }

    @Override
    protected void triggerPreAnim() {
        if (this.evolved()){
            this.triggerAnim("attack","attack");
        }else {
            this.triggerAnim("attack",attackAnim ? "attack_1" : "attack_2");
        }
        this.attackAnim = !attackAnim;
    }

    @Override
    public Component getTypeName() {
        return this.evolved() ? Component.translatable("entity.mineclash.skeleton_general") :
                Component.translatable("entity.mineclash.skeleton");
    }

    @Override
    protected double getAttackRange() {
        return this.evolved() ? 1.6D : super.getAttackRange();
    }

    @Override
    public boolean shouldHaveShield() {
        return this.evolved();
    }

    @Override
    public ResourceLocation shieldLayerId() {
        return HealthLayerDefinitions.SKELETON_GENERAL_SHIELD;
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
    protected SoundEvent getDeathSound() {
        return this.evolved() ? CRSoundEvents.GENERAL_DEATH.get() : super.getDeathSound();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this,"shield",this::shieldController));
    }
    @Override
    protected void configureAttack(AnimationController<ClashMob> attack) {
        super.configureAttack(attack);
        attack.triggerableAnim("evo_attack", RawAnimation.begin().thenPlay("attack"));
        attack.triggerableAnim("attack_1", RawAnimation.begin().thenPlay("attack_1"));
        attack.triggerableAnim("attack_2", RawAnimation.begin().thenPlay("attack_2"));
    }

    private <T extends GeoAnimatable> PlayState shieldController(AnimationState<T> state) {
        return HealthLayers.isLayerBroken(this, HealthLayerDefinitions.SKELETON_GENERAL_SHIELD)
                ? state.setAndContinue(SHIELD_BREAK) : PlayState.STOP;
    }
}
