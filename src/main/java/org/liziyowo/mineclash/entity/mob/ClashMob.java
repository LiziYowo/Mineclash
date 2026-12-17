package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.entity.ai.SquadRelations;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.liziyowo.mineclash.CRLeveled;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class ClashMob extends PathfinderMob implements GeoEntity {

    // 只复用只读的动作定义。控制器和播放进度必须由每个实体自己的缓存持有。
    protected static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Boolean> EVOLVED = SynchedEntityData.defineId(ClashMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HEROIC = SynchedEntityData.defineId(ClashMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BOOSTED = SynchedEntityData.defineId(ClashMob.class, EntityDataSerializers.BOOLEAN);

    private static final String TAG_SKILL_USED = "usedHeroSkill";

    protected ClashMob(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    protected enum Rarity{
        UNDEFINED,
        COMMON,
        RARE,
        EPIC,
        LEGENDARY,
        HERO
    }

    public abstract Rarity getRarity();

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
        targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.registerCustomGoals();
        super.registerGoals();
    }

    protected void registerCustomGoals(){}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EVOLVED, false);
        builder.define(HEROIC,false);
        builder.define(BOOSTED,false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("Evolved",this.evolved());
        compound.putBoolean("Heroic",this.heroic());
        compound.putBoolean("Boosted",this.boosted());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (!compound.contains("MineClashLevel") && compound.contains("Level")) setLevel(compound.getInt("Level"));
        if (compound.contains("Evolved")) this.setEvolved(compound.getBoolean("Evolved"));
        if (compound.contains("Heroic")) this.setHeroic(compound.getBoolean("Heroic"));
        if (compound.contains("Boosted")) this.setBoosted(compound.getBoolean("Boosted"));
    }

    private int getMinLevel(){
        return switch (this.getRarity()){
            case COMMON -> 1;
            case RARE -> 3;
            case EPIC -> 6;
            case LEGENDARY -> 9;
            case HERO -> 11;
            default -> 1;
        };
    }

    /** 等级实际存放在 {@link CRLeveled}（LivingEntity 层），这里只是保留原有调用入口。 */
    public void setLevel(int l){
        CRLeveled.set(this, l);
    }

    public int getLevel(){
        return CRLeveled.of(this);
    }

    protected double getLevelMultiplier(){
        return CRLeveled.multiplier(this);
    }

    public void setEvolved(boolean e){
        boolean evolve = evolvable() && e;
        entityData.set(EVOLVED,evolve);
        if (evolve) setHeroic(false);
    }

    public boolean evolved(){
        return evolvable() && entityData.get(EVOLVED);
    }

    /** 被技能（例如勇者小皮卡的煎饼强化）升级过的单位使用强化等级牌。 */
    public void setBoosted(boolean boosted){
        entityData.set(BOOSTED,boosted);
    }

    public boolean boosted(){
        return entityData.get(BOOSTED);
    }

    public boolean evolvable(){
        return false;
    }

    public void setHeroic(boolean h){
        boolean heroic = enableHeroic() && h;
        entityData.set(HEROIC,heroic);
        if (heroic) setEvolved(false);
    }

    public boolean heroic(){
        return enableHeroic() && entityData.get(HEROIC);
    }

    public boolean enableHeroic(){
        return false;
    }

    protected void useHeroSkill(){this.getPersistentData().putBoolean(TAG_SKILL_USED,true);}

    protected boolean canUseHeroSkill(){return !this.getPersistentData().getBoolean(TAG_SKILL_USED) && this.heroic() && this.enableHeroic();}

    @Override
    protected void tickDeath() {
        super.tickDeath();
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
