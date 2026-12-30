package org.liziyowo.mineclash.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.liziyowo.mineclash.CRAttributes;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.entity.ai.CardTargeting;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.entity.ai.SquadRelations;
import org.liziyowo.mineclash.unit.ClashUnit;
import org.liziyowo.mineclash.unit.ClashMobDefinitions;
import org.liziyowo.mineclash.util.TargetUtils;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class ClashMob extends PathfinderMob implements GeoEntity, ClashUnit {

    // 只复用只读的动作定义。控制器和播放进度必须由每个实体自己的缓存持有。
    protected static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected ClashMob(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other != null && (super.isAlliedTo(other)
                || SquadRelations.sameSide(this, other));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2,new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(3,new RandomStrollGoal(this,1.0D));
        goalSelector.addGoal(4,new RandomLookAroundGoal(this));
        // Cards retaliate through the shared selector. A separate vanilla target goal
        // would overwrite orders and clear a valid lock again when that goal stops.
        targetSelector.addGoal(0, new HurtByTargetGoal(this) {
            @Override public boolean canUse() {
                return !CardTargeting.controlled(ClashMob.this) && super.canUse();
            }

            @Override public boolean canContinueToUse() {
                return !CardTargeting.controlled(ClashMob.this) && super.canContinueToUse();
            }
        });
        this.registerCustomGoals();
        super.registerGoals();
    }

    protected void registerCustomGoals(){}

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            LivingEntity target = this.getTarget();
            if (target != null && !this.canTargetByState(target)) {
                this.setTarget(null);
            }
        }
    }

    /** 攻击距离统一由原版 {@code player.entity_interaction_range} 属性决定。 */
    public double interactionRange() {
        return this.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
    }

    /**
     * 该单位任意一种攻击可达到的最大竖直半高。
     *
     * <p>用于目标选择的合法性判断：例如精英火枪手远程攻击可对空，
     * 即使近战保底攻击不能对空，也不应让整个单位拒绝空中目标。</p>
     */
    public double targetReachHalfHeight() {
        double max = -1.0D;
        for (WrappedGoal wrapped : this.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof GenericAttackGoal<?> goal && !goal.usesLegacyRange()) {
                max = Math.max(max, goal.verticalHalfHeight());
            }
        }
        return max < 0.0D ? this.getBbHeight() * 0.75D : max;
    }

    /** 目标当前是否在单位的可攻击高度范围内。 */
    public boolean canTargetByState(LivingEntity target) {
        return TargetUtils.isTargetReachableInHeight(this, target, targetReachHalfHeight());
    }

    /** 护盾上限（{@code mineclash:shield_health} 属性）。 */
    public float shieldHealthMax() {
        return (float) this.getAttributeValue(CRAttributes.SHIELD_HEALTH);
    }

    /** 过量生命上限相对最大生命值的比例（{@code mineclash:excess_health_ratio} 属性）。 */
    public float excessHealthRatio() {
        return (float) this.getAttributeValue(CRAttributes.EXCESS_HEALTH_RATIO);
    }

    /** 定义版本变化后（数据包重载 / 服务端同步）重新应用基础属性。 */
    public void refreshDefinitionIfNeeded() {
        ClashMobDefinitions.refreshIfNeeded(this);
    }

    /** 定义变化后的单位级刷新；目前仅 ClashMob 需要重建 AI 目标。 */
    public void onDefinitionChanged(boolean rebuildGoals) {
        if (rebuildGoals && !this.level().isClientSide()) {
            this.goalSelector.removeAllGoals(goal -> true);
            this.targetSelector.removeAllGoals(goal -> true);
            this.registerGoals();
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        // 旧存档的 Level 字段迁移到 LivingEntity 上的统一等级字段。
        if (!compound.contains("MineClashLevel") && compound.contains("Level")) {
            CRLeveled.set(this, compound.getInt("Level"));
        }
        // 旧版卡牌部署计时直接存 NoAI；迁移到通用附件机制后清掉残留计时，
        // 避免旧存档在部署中途退出时把单位永久冻结。
        if (compound.contains("MineClashCardDeployTicks")) {
            if (!compound.getBoolean("MineClashCardDeployRestoreNoAi")) {
                this.setNoAi(false);
            }
            compound.remove("MineClashCardDeployTicks");
            compound.remove("MineClashCardDeployRestoreNoAi");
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
        AnimationController<ClashMob> main = new AnimationController<>(this, "main", 5, this::mainController);
        AnimationController<ClashMob> attack = new AnimationController<>(this, "attack", this::attackController);
        configureMain(main);
        configureAttack(attack);
        controllers.add(main);
        controllers.add(attack);
    }

    /** 每个控制器创建时只调用一次。死亡等特殊动作应在这里登记，避免漏掉首帧之前的事件。 */
    protected void configureMain(AnimationController<ClashMob> main) {
        main.triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("death"));
    }

    /** 有独立招式的兵种覆写此方法。保留默认攻击时，先调用 super.configureAttack。 */
    protected void configureAttack(AnimationController<ClashMob> attack) {
        attack.triggerableAnim("attack", RawAnimation.begin().thenPlay("attack"));
    }

    /** 每帧只选取要播放的循环。 */
    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        return state.setAndContinue(state.isMoving() ? WALK : IDLE);
    }

    protected <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
