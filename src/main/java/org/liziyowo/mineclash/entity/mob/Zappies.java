package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.network.ZapBoltPayload;
import org.liziyowo.mineclash.network.ZapImpactPayload;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Zappies extends ClashMob {
    /**
    * <a href="https://clashroyale.fandom.com/wiki/Zappies">...</a>
    */
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RangedAttackProfile RANGED_PROFILE = RangedAttackProfile.builder(TrajectoryMode.HITSCAN)
            .launchPoint(RangedAttackProfile.LaunchPoint.feet(0.0D, 0.0D))
            .aim(AimMode.CURRENT, 0.0D)
            .build();

    public Zappies(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,21.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE,4.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE,1.0D)
                .add(Attributes.FOLLOW_RANGE,64.0D);
    }

    @Override
    public Rarity getRarity() {
        return null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1,new GenericAttackGoal<>(this,9.0D,16,14,14,1.2D){
            @Override
            public void onAttackStart() {
                mob.triggerAnim("attack","attack");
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
        if (!this.level().isClientSide()){
            if (this.isInWaterRainOrBubble()) {
                this.hurt(CRDamageSources.mobElectric(this),1.0f);
            }
        }
        super.tick();
    }

    public void performRangedAttack(LivingEntity target) {
        RangedAttackService.launch(this, target, RANGED_PROFILE, launch -> {
            if (target.hurt(CRDamageSources.mobElectric(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                target.addEffect(new MobEffectInstance(CREffects.STUN,10));
            }
            this.playSound(CRSoundEvents.ZAP_ATTACK.get());
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(this,
                    new ZapBoltPayload(this.getId(), target.getId(), 10, 0.075F));
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(this,
                    new ZapImpactPayload(this.getId(), target.getId(), 0.15F, 6));
        });
    }

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        this.triggerAnim("main","death");
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= 40 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte)60);
            this.remove(Entity.RemovalReason.KILLED);
        }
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
        controllers.add(new AnimationController<>(this,"main",5,this::mainController));
        controllers.add(new AnimationController<>(this,"attack",this::attackController));
    }

    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state){
        if (state.isMoving()){
            state.setAnimation(RawAnimation.begin().thenLoop("walk"));
        }
        else state.setAnimation(RawAnimation.begin().thenLoop("idle"));

        state.getController().triggerableAnim("death",RawAnimation.begin().thenPlayAndHold("death"));
        return PlayState.CONTINUE;
    }

    protected <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state){
        state.getController().setAnimationSpeed(1.5d);
        state.getController().triggerableAnim("attack",RawAnimation.begin().thenPlay("attack"));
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
