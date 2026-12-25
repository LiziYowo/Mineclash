package org.liziyowo.mineclash.entity.mob;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.Butterfly;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinitions;
import org.liziyowo.mineclash.unit.ClashUnit;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;

public class Pekka extends ClashMeleeMob implements HealthLayerHooks {

//    https://clashroyale.fandom.com/wiki/P.E.K.K.A.
//    https://clashroyale.fandom.com/wiki/P.E.K.K.A./Evolution

    private static final EntityDataAccessor<Integer> GLOW_TICKS = SynchedEntityData.defineId(Pekka.class, EntityDataSerializers.INT);
    /**
     * 被蝴蝶治疗时的强光总时长（tick）= 爬升 + 峰值维持 + 回落，之后回到常态微光。
     */
    public static final int GLOW_DURATION = 40;
    /** 从常态爬升到峰值所需 tick（渲染层用，不参与同步） */
    public static final float GLOW_RISE_TICKS = 10.0F;
    /** 峰值维持时长 tick（渲染层用，不参与同步） */
    public static final float GLOW_HOLD_TICKS = 10.0F;
    private boolean attackAnim = true;

    public Pekka(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public ResourceLocation excessLayerId() {
        return HealthLayerDefinitions.PEKKA_EXCESS;
    }

    @Override
    protected int getPreAttackTicks() {
        return 10;
    }

    @Override
    protected int getPostAttackTicks() {
        return 13;
    }

    @Override
    protected DamageSource getSource() {
        return CRDamageSources.heavyAttack(this);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GLOW_TICKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()){
            int ticks = this.getGlowTicks();
            if (ticks > 0) entityData.set(GLOW_TICKS, ticks-1);
        }
    }

    public void triggerBladeGlow() {
        entityData.set(GLOW_TICKS, GLOW_DURATION);
    }

    public int getGlowTicks() {
        return entityData.get(GLOW_TICKS);
    }

    @Override
    protected void triggerPreAnim() {
        if (this.evolved()){
            this.triggerAnim("attack","attack_evo");
        }else {
            this.triggerAnim("attack",attackAnim ? "attack_right" : "attack_left");
            this.attackAnim = !attackAnim;
        }
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity entity) {
        if (!level.isClientSide()){
            if (this.evolved()){
                float hitPoints = entity.getMaxHealth();
                ClashUnit killed = ClashUnit.of(entity);
                if (killed != null) hitPoints*=killed.getLevelMultiplier();
                float amountModifier = (float) this.getLevelMultiplier();
                float healAmount;
                if (hitPoints >= 80.0F * amountModifier){
                    healAmount = 24.0f;
                }else if (hitPoints >= 40.0F * amountModifier){
                    healAmount = 12.0f;
                }else healAmount = 6.0f;
                Vec3 spawnPos = new Vec3(entity.getX(), entity.getBoundingBox().maxY, entity.getZ());
                level.addFreshEntity(new Butterfly(level, this, spawnPos, healAmount));
            }
        }
        return super.killedEntity(level, entity);
    }

    @Override
    public boolean canDisableShield() {
        return true;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return CRSoundEvents.PEKKA_DEATH.get();
    }

    @Override
    protected SoundEvent getAttackSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_PEKKA_ATTACK.get() : CRSoundEvents.PEKKA_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_PEKKA_HIT.get() : CRSoundEvents.PEKKA_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_PEKKA_STEP.get() : CRSoundEvents.PEKKA_STEP.get();
    }

    @Override
    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        state.getController().triggerableAnim("attack_evo",RawAnimation.begin().thenPlay("attack"));
        state.getController().triggerableAnim("attack_right",RawAnimation.begin().thenPlay("attack_1"));
        state.getController().triggerableAnim("attack_left",RawAnimation.begin().thenPlay("attack_2"));
        return PlayState.STOP;
    }
}
