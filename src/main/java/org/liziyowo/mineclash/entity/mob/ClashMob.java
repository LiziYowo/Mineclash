package org.liziyowo.mineclash.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.liziyowo.mineclash.CRAttributes;
import org.liziyowo.mineclash.unit.ClashUnit;
import org.liziyowo.mineclash.unit.ClashMobDefinitions;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class ClashMob extends PathfinderMob implements GeoEntity, ClashUnit {

    AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected ClashMob(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2,new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(3,new RandomStrollGoal(this,1.0D));
        goalSelector.addGoal(4,new RandomLookAroundGoal(this));
        targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.registerCustomGoals();
        super.registerGoals();
    }

    protected void registerCustomGoals(){}

    /** 攻击距离统一由原版 {@code player.entity_interaction_range} 属性决定。 */
    public double interactionRange() {
        return this.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
    }

    /** 护盾上限（{@code mineclash:shield_health} 属性）。 */
    public float shieldHealthMax() {
        return (float) this.getAttributeValue(CRAttributes.SHIELD_HEALTH);
    }

    /** 过量生命上限相对最大生命值的比例（{@code mineclash:excess_health_ratio} 属性）。 */
    public float excessHealthRatio() {
        return (float) this.getAttributeValue(CRAttributes.EXCESS_HEALTH_RATIO);
    }

    /**
     * 定义版本变化后（数据包重载 / 服务端同步）重新应用基础属性。
     */
    public void refreshDefinitionIfNeeded() {
        ClashMobDefinitions.refreshIfNeeded(this);
    }

    /**
     * 定义变化后的单位级刷新；目前仅 ClashMob 需要重建 AI 目标。
     */
    public void onDefinitionChanged(boolean rebuildGoals) {
        if (rebuildGoals && !this.level().isClientSide()) {
            this.goalSelector.removeAllGoals(goal -> true);
            this.targetSelector.removeAllGoals(goal -> true);
            this.registerGoals();
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        this.triggerAnim("main","death");
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (this.deathTime >= customDeathTime() && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte)60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    protected int customDeathTime(){
        return 20;
    }

    @Override
    public Component getTypeName() {
        Component name = super.getTypeName();
        if (this.evolved()){
            return Component.translatable("entity.mineclash.evolved",name);
        }
        if (this.heroic()){
            return Component.translatable("entity.mineclash.heroic",name);
        }
        return name;
    }

    @Override
    protected void playAttackSound() {
        if (getAttackSound() != null) this.playSound(getAttackSound(),1.0f,1.0f);
        if (getHitSound() != null) this.playSound(getHitSound(),1.0F,random.nextFloat()*0.4F + 0.8F);
    }

    protected abstract SoundEvent getAttackSound();

    protected abstract SoundEvent getHitSound();

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        if (getStepSound()!=null){
            this.playSound(getStepSound(), 0.15F, 1.0F);
        }else
            super.playStepSound(pos,block);
    }

    protected abstract SoundEvent getStepSound();

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main",5, this::mainController));
        controllers.add(new AnimationController<>(this,"attack",this::attackController));
    }

    protected  <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (state.isMoving()) {
            state.setAnimation(RawAnimation.begin()
                    .thenLoop("walk"));
        } else {
            state.setAnimation(RawAnimation.begin()
                    .thenLoop("idle"));
        }
        state.getController().triggerableAnim("death",RawAnimation.begin().thenPlayAndHold("death"));
        return PlayState.CONTINUE;
    }

    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        state.getController().triggerableAnim("attack",RawAnimation.begin().thenPlay("attack"));
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
