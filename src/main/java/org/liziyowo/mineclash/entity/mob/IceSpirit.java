package org.liziyowo.mineclash.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.BallisticConstraint;
import org.liziyowo.mineclash.combat.BallisticPhysics;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.entity.IceBlast;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.util.SplashUtils;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class IceSpirit extends ClashMob {

    /*
    https://clashroyale.fandom.com/wiki/Ice_Spirit
    */

    private boolean launched = false;
    private static final RangedAttackProfile RANGED_PROFILE = RangedAttackProfile.builder(TrajectoryMode.BALLISTIC)
            .launchPoint(RangedAttackProfile.LaunchPoint.feet(0.0D, 0.0D))
            .aim(AimMode.CURRENT, 0.0D)
            .ballistic(new RangedAttackProfile.BallisticParameters(
                    BallisticPhysics.living(0.08D),
                    new BallisticConstraint.ArcHeuristic(0.8D, 0.5D, 0.5D, 6.0D, 60.0D),
                    0.5D,
                    1
            ))
            .build();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public IceSpirit(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.5D)
                .add(Attributes.ATTACK_DAMAGE, 4.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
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
        this.goalSelector.addGoal(0, new IceSpiritGoal(this));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        super.registerGoals();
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
    public void tick() {
        if (!level().isClientSide){
            BlockPos pos = this.blockPosition();
            if (level().getBiome(pos).is(BiomeTags.SNOW_GOLEM_MELTS) || level().isRainingAt(pos)){
                this.hurt(this.damageSources().onFire(),1.0f);
            }
        }
        super.tick();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !launched && super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        this.triggerAnim("main","death");
        this.deathTime = -10;
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this,"main",this::mainController));
    }

    @Override
    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (state.isMoving()){
            state.setAnimation(RawAnimation.begin().thenLoop("walk"));
        }
        else state.setAnimation(RawAnimation.begin().thenLoop("idle"));

        state.getController().triggerableAnim("launch",RawAnimation.begin().thenPlay("jump"))
                .triggerableAnim("explode",RawAnimation.begin().thenPlayAndHold("explode"))
                .triggerableAnim("death",RawAnimation.begin().thenPlayAndHold("death"));

        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private void explode(LivingEntity target) {
        if (!this.level().isClientSide) {
            ServerLevel level = (ServerLevel) this.level();
            this.playSound(CRSoundEvents.ICE_SPIRIT_EXPLODE.get(), 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.SNOWFLAKE,this.getX(),this.getY(),this.getZ(),50,0.5d,0.5d,0.5d,0.2f);
            float attackDamage = (float) this.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
            SplashUtils.forEachInSphere(level, this.getBoundingBox().getCenter(), 2.0D,
                    entity -> !entity.isAlliedTo(this),
                    entity -> {
                        if (entity.hurt(CRDamageSources.mobFreeze(this), attackDamage)) {
                            entity.addEffect(new MobEffectInstance(CREffects.FREEZE, IceBlast.FREEZE_TICKS));
                        }
                    });
            if (this.evolved()){
                level.addFreshEntity(new IceBlast(level, this, target, attackDamage, IceBlast.DEFAULT_DELAY));
            }
            this.discard();
        }
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return CRSoundEvents.ICE_SPIRIT_DEATH.get();
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SNOW_GOLEM_HURT;
    }

    public static class IceSpiritGoal extends GenericAttackGoal<IceSpirit> {

        public IceSpiritGoal(IceSpirit mob) {
            super(mob, 8.0D, 8, 0, 0, 1.5D);
        }

        @Override
        protected void performAttack(LivingEntity target) {
            RangedAttackService.launch(this.mob, target, RANGED_PROFILE, launch -> {
                this.mob.setDeltaMovement(launch.velocity());
                this.mob.setOnGround(false);
                this.mob.getNavigation().stop();
                this.mob.launched = true;
                this.mob.playSound(CRSoundEvents.SPIRITS_ATTACK.get());
                this.mob.triggerAnim("main","launch");
            });
        }

        @Override
        protected void handlePostAttack() {
            if (this.mob.getBoundingBox().intersects(currentTarget.getHitbox()) || this.mob.onGround()) {
               this.mob.explode(currentTarget);
            }
        }
    }
}
