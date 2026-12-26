package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.api.CardLevelApi;
import org.liziyowo.mineclash.util.SplashUtils;
import org.liziyowo.mineclash.entity.ai.SummonTeams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.building.Building;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Golem extends PathfinderMob implements GeoEntity {
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(Golem.class, EntityDataSerializers.INT);

    private boolean attackAnim = true;

    public Golem(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Skeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0,new GenericAttackGoal<>(this,0.5 * this.getSize() - 0.25D,20,15,15,1.2D){
            @Override
            protected void performAttack(LivingEntity target) {
                super.performAttack(target);
                mob.attackAnim = !mob.attackAnim;
            }

            @Override
            public void onAttackStart() {
                this.mob.triggerAnim("attack",mob.attackAnim ? "attack_right":"attack_left");
            }
        });
        targetSelector.addGoal(0,new NearestAttackableTargetGoal<>(this, Building.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE,2);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (SIZE.equals(key)) {
            this.refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Size",this.getSize());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setSize(compound.getInt("Size"),false);
    }

    public void setSize(int size, boolean resetHealth) {
        int i = Mth.clamp(size, 1, 64);
        this.entityData.set(SIZE, i);
        this.reapplyPosition();
        this.refreshDimensions();
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160*i - 120);
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.15D + 0.01D*i);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3*i);
        if (resetHealth) {
            this.setHealth(this.getMaxHealth());
        }
    }

    public int getSize() {
        return this.entityData.get(SIZE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide()){
            AABB box = this.getBoundingBox();
            int particleCount = (int) (30 * Math.pow(0.5F + getSize()*0.5F,3) * (Math.log10(amount) + 1));
            for (int i = 0; i < particleCount; i++) {
                double x = box.minX + random.nextDouble() * (box.maxX - box.minX);
                double y = box.minY + random.nextDouble() * (box.maxY - box.minY);
                double z = box.minZ + random.nextDouble() * (box.maxZ - box.minZ);
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DRIPSTONE_BLOCK.defaultBlockState()), x, y, z,0,0,0);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource damageSource) {
        this.playSound(CRSoundEvents.GOLEM_DEATH.get(),getSoundsVolume(),getSoundsPitch());
        if (!damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (!this.level().isClientSide) {
                SplashUtils.forEachEnemyInCylinder(this, this.getBoundingBox().getCenter(),
                        2.0D * this.getSize(), 2.0D * this.getSize(),
                        entity -> entity.hurt(damageSources().mobAttack(this), 5 * this.getSize() - 1));
                if (this.getSize() > 1){
                    Component component = this.getCustomName();
                    float f = this.getDimensions(this.getPose()).width();
                    float f1 = f / 2.0F;

                    var children = new java.util.ArrayList<Mob>(); // Neo: Children list for MobSplitEvent.

                    for (int l = 0; l < 2; l++) {
                        float f2 = ((float)(l % 2) - 0.5F) * f1;
                        float f3 = ((float)(l / 2) - 0.5F) * f1;
                        Golem golem = CREntities.GOLEM.get().create(this.level());
                        if (golem != null) {
                            if (this.isPersistenceRequired()) {
                                golem.setPersistenceRequired();
                            }

                            golem.setCustomName(component);
                            golem.setNoAi(this.isNoAi());
                            golem.setInvulnerable(this.isInvulnerable());
                            golem.setTarget(this.getTarget());
                            golem.setSize(getSize()/2, true);
                            golem.moveTo(this.getX() + (double)f2, this.getY() + 0.5, this.getZ() + (double)f3, this.random.nextFloat() * 360.0F, 0.0F);
                            children.add(golem);
                        }
                    }

                    if (!net.neoforged.neoforge.event.EventHooks.onMobSplit(this, children).isCanceled()) {
                        for (Mob child : children) {
                            if (CRLeveled.mode(this) == LevelMode.CARD) CardLevelApi.inherit(this, child);
                            else SummonTeams.link(this, child);
                            this.level().addFreshEntity(child);
                        }
                    }
                    this.discard();
                    return;
                }
            }
        }
        super.die(damageSource);
    }

    @Override
    protected Component getTypeName() {
        int level = (int) Math.floor(Math.log(this.getSize()) / Math.log(2));
        return Component.translatable("entity.mineclash.golem_" + level);
    }

    @Override
    public boolean isPushedByFluid(FluidType type) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public void push(double x, double y, double z) {

    }

    private float getSoundsVolume(){
        return 1.0F * getSize();
    }

    private float getSoundsPitch(){
        return 2.0F / getSize();
    }

    @Override
    protected void playAttackSound() {
        this.playSound(CRSoundEvents.GOLEM_ATTACK.get(), getSoundsVolume(), getSoundsPitch());
        this.playSound(CRSoundEvents.GOLEM_HIT.get(), getSoundsVolume(), 1.0F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        super.playStepSound(pos, state);
        this.playSound(CRSoundEvents.GOLEM_STEP.get(), getSoundsVolume()*0.15f, getSoundsPitch());
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(0.5F + getSize()*0.5F);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        this.refreshDimensions();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::mainController));
        controllers.add(new AnimationController<>(this, "attack", state -> PlayState.STOP)
                .triggerableAnim("attack_right", RawAnimation.begin().thenPlay("attack_1"))
                .triggerableAnim("attack_left", RawAnimation.begin().thenPlay("attack_2")));
    }

    private <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        return state.setAndContinue(state.isMoving() ? WALK : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
