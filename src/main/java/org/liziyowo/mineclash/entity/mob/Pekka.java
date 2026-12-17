package org.liziyowo.mineclash.entity.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.Butterfly;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;

import java.util.List;

public class Pekka extends ClashMeleeMob implements HealthLayerHost {

//    https://clashroyale.fandom.com/wiki/P.E.K.K.A.
//    https://clashroyale.fandom.com/wiki/P.E.K.K.A./Evolution

    private static final EntityDataAccessor<Float> EXTRA_HEALTH = SynchedEntityData.defineId(Pekka.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> GLOW_TICKS = SynchedEntityData.defineId(Pekka.class, EntityDataSerializers.INT);
    private static final Float EXTRA_HEALTH_CAP = 0.5f;
    /**
     * 被蝴蝶治疗时的强光总时长（tick）= 爬升 + 峰值维持 + 回落，之后回到常态微光。
     */
    public static final int GLOW_DURATION = 40;
    /** 从常态爬升到峰值所需 tick（渲染层用，不参与同步） */
    public static final float GLOW_RISE_TICKS = 10.0F;
    /** 峰值维持时长 tick（渲染层用，不参与同步） */
    public static final float GLOW_HOLD_TICKS = 10.0F;
    private boolean attackAnim = true;
    private final HealthLayer overflowLayer = SimpleHealthLayer.overflow(
            this::getExtraHealth,
            () -> this.getMaxHealth() * EXTRA_HEALTH_CAP,
            this::setExtraHealth
    );
    private final List<HealthLayer> healthLayers = List.of(overflowLayer);

    public Pekka(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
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
    protected double getAttackRange() {
        return 1.2D;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 156.0D)
                .add(Attributes.ATTACK_DAMAGE, 34.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.17D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.EPIC;
    }

    @Override
    public boolean evolvable() {
        return true;
    }

    @Override
    protected DamageSource getSource() {
        return CRDamageSources.heavyAttack(this);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EXTRA_HEALTH, 0.0F);
        builder.define(GLOW_TICKS, 0);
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
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("ExtraHealth",this.getExtraHealth());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setExtraHealth(compound.getFloat("ExtraHealth"));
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
                if (entity instanceof ClashMob mob) hitPoints*=mob.getLevelMultiplier();
                float amountModifier = (float) this.getLevelMultiplier();
                float healAmount;
                if (hitPoints >= 80.0F * amountModifier){
                    healAmount = 24.0f;
                }else if (hitPoints >= 40.0F * amountModifier){
                    healAmount = 12.0f;
                }else healAmount = 6.0f;
                // 觉醒皮卡不立即回血，而是在敌人阵亡处留下蝴蝶，由蝴蝶飞回来完成治疗
                // 取包围盒顶面 = 被击杀生物的头顶，大体型/小体型单位都不会偏
                Vec3 spawnPos = new Vec3(entity.getX(), entity.getBoundingBox().maxY, entity.getZ());
                level.addFreshEntity(new Butterfly(level, this, spawnPos, healAmount));
            }
        }
        return super.killedEntity(level, entity);
    }

    @Override
    public float getHealth() {
        return super.getHealth() + this.getExtraHealth();
    }

    public float getExtraHealth() {
        return entityData.get(EXTRA_HEALTH);
    }

    public void setExtraHealth(float amount) {
        entityData.set(EXTRA_HEALTH,Math.min(amount,this.getMaxHealth() * EXTRA_HEALTH_CAP));
    }

    @Override
    public List<HealthLayer> healthLayers() {
        return healthLayers;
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
