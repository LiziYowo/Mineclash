package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.network.CRPayloads;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.network.ZapBoltPayload;
import org.liziyowo.mineclash.network.ZapImpactPayload;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.core.object.PlayState;

public class Zappies extends ClashMob {
    /**
     * <a href="https://clashroyale.fandom.com/wiki/Zappies">...</a>
     */
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Zappies(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new GenericAttackGoal<>(this, this::interactionRange,
                this::interactionRange, 16, 14, 14, 1.2D) {
            @Override
            public void onAttackStart() {
                mob.triggerAnim("attack", "attack");
            }

            @Override
            protected void performAttack(LivingEntity target) {
                mob.performRangedAttack(target);
            }
        });
        super.registerGoals();
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            if (this.isInWaterRainOrBubble()) {
                this.hurt(CRDamageSources.mobElectric(this), 1.0f);
            }
        }
        super.tick();
    }

    public void performRangedAttack(LivingEntity target) {
        if (target.hurt(CRDamageSources.mobElectric(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
            target.addEffect(new MobEffectInstance(CREffects.STUN.get(), 10));
        }
        this.playSound(CRSoundEvents.ZAP_ATTACK.get());
        CRPayloads.sendToPlayersTrackingEntityAndSelf(this,
                new ZapBoltPayload(this.getId(), target.getId(), 10, 0.075F));
        CRPayloads.sendToPlayersTrackingEntityAndSelf(this,
                new ZapImpactPayload(this.getId(), target.getId(), 0.15F, 6));
    }

    @Override
    protected int customDeathTime() {
        return 40;
    }

    @Override
    protected SoundEvent getAttackSound() {
        return null;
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
        controllers.add(new AnimationController<>(this, "main", 5, this::mainController));
        controllers.add(new AnimationController<>(this, "attack", this::attackController));
    }

    protected <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        state.getController().setAnimationSpeed(1.5d);
        state.getController().triggerableAnim("attack", RawAnimation.begin().thenPlay("attack"));
        return PlayState.STOP;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return CRSoundEvents.ZAPPIES_DEATH.get();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
