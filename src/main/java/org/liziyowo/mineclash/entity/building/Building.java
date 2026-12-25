package org.liziyowo.mineclash.entity.building;

import org.liziyowo.mineclash.util.BlockUtils;
import org.liziyowo.mineclash.util.TargetUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class Building extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float attackRadius = 16.0F;
    private int liveDuration = 0;
    private int liveTicks = 0;

    protected Building(EntityType<? extends PathfinderMob> entityType, Level level,int liveDuration,float attackRange) {
        super(entityType, level);
        this.setLiveDuration(liveDuration);
        this.setAttackRadius(attackRange);
    }

    protected Building(EntityType<? extends PathfinderMob> entityType, Level level,int liveDuration) {
        super(entityType, level);
        this.setLiveDuration(liveDuration);
    }

    protected Building(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createBuildingAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED,0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE,0.0D)
                .add(Attributes.FOLLOW_RANGE,64.0D);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(0,new HurtByTargetGoal(this));
        super.registerGoals();
    }

    protected boolean isEternal(){
        return liveDuration <= 0;
    }

    protected void setLiveTicks(int liveTicks) {
        this.liveTicks = liveTicks;
    }

    protected int getLiveTicks() {
        return liveTicks;
    }

    protected void setLiveDuration(int liveDuration) {
        this.liveDuration = liveDuration;
    }

    protected int getLiveDuration() {
        return liveDuration;
    }

    public void setAttackRadius(float attackRadius) {
        this.attackRadius = attackRadius;
    }

    public float getAttackRadius() {
        return attackRadius;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("LiveTicks",getLiveTicks());
        compound.putInt("LiveDuration",getLiveDuration());
        compound.putFloat("AttackRadius", getAttackRadius());
        super.addAdditionalSaveData(compound);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("AttackRadius")){setAttackRadius(compound.getFloat("AttackRadius"));}
        if (compound.contains("LiveDuration")){setLiveDuration(compound.getInt("LiveDuration"));}
        if (compound.contains("LiveTicks")){setLiveTicks(compound.getInt("LiveTicks"));}
    }

    @Override
    public void tick() {
        this.setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide()){
            BlockUtils.breakBlocksInBoundingBox(this);
            if (getBlockStateOn().isAir()){
                for (int i = 1; i <= 32; i++){
                    BlockPos abovePos = getOnPos().above(i);
                    BlockPos belowPos = getOnPos().below(i);
                    if (level().getBlockState(belowPos).isSolid()){
                        this.setPos(belowPos.getCenter().add(0,0.5D,0));
                        break;
                    }
                    if (level().getBlockState(abovePos).isSolid()){
                        this.setPos(abovePos.getCenter().add(0,0.5D,0));
                        break;
                    }
                }
            }
            else {
                this.setPos(getOnPos().getCenter().add(0,0.5D,0));
            }
            if (!isEternal()){
                liveTicks++;
                float remainLife = getLiveDuration() - getLiveTicks();
                if (remainLife > 0){
                    setHealth(getHealth() - getMaxHealth() / getLiveDuration());
                }else {
                    discard();
                }
            }
            if(getTarget() != null){
                double range = getAttackRadius() + this.getBbWidth() * 0.5;
                if (!TargetUtils.isWithinCylinder(this, getTarget(), range, getAttackRadius())){
                    setTarget(null);
                }
            }
        }
        super.tick();
    }

    @Override
    protected void tickDeath() {
        float f = (this.random.nextFloat() - 0.5F) * getBbWidth();
        float f1 = (this.random.nextFloat() - 0.5F) * getBbHeight();
        float f2 = (this.random.nextFloat() - 0.5F) * getBbWidth();
        this.level().addParticle(ParticleTypes.EXPLOSION_EMITTER, this.getX() + (double)f, this.getY() + (double)f1, this.getZ() + (double)f2, 0.0, 0.0, 0.0);
        super.tickDeath();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushedByFluid(FluidType type) {
        return false;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public void setRemainingFireTicks(int remainingFireTicks) {}

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.WITHER_BREAK_BLOCK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
