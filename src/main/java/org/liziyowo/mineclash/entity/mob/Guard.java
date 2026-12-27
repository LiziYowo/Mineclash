package org.liziyowo.mineclash.entity.mob;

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

public class Guard extends AbstractClashSkeleton implements HealthLayerHooks {
    private static final RawAnimation SHIELD_BREAK = RawAnimation.begin()
            .then("shield.break", Animation.LoopType.PLAY_ONCE).thenLoop("shield.broken");

    public Guard(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getPostAttackTicks() {
        return 5;
    }

    @Override
    public ResourceLocation shieldLayerId() {
        return HealthLayerDefinitions.GUARD_SHIELD;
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
        return HealthLayers.isLayerBroken(this, HealthLayerDefinitions.GUARD_SHIELD)
                ? state.setAndContinue(SHIELD_BREAK) : PlayState.STOP;
    }
}
