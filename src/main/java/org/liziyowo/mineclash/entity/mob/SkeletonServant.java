package org.liziyowo.mineclash.entity.mob;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.entity.Soulmote;
import org.liziyowo.mineclash.entity.ai.FollowSummonerGoal;
import org.liziyowo.mineclash.entity.ai.SummonOrders;
import org.liziyowo.mineclash.entity.ai.SquadCombat;
import org.liziyowo.mineclash.unit.ClashUnit;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.UUID;

public class SkeletonServant extends AbstractClashSkeleton implements OwnableEntity, TraceableEntity {

    private static final EntityDataAccessor<Boolean> SHADOW = SynchedEntityData.defineId(SkeletonServant.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WITCH_HEALER = SynchedEntityData.defineId(SkeletonServant.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EVO_ARMY = SynchedEntityData.defineId(SkeletonServant.class, EntityDataSerializers.BOOLEAN);

    private boolean attackAnim = true;
    private UUID ownerUUID;
    private final SummonOrders.Watch watch = new SummonOrders.Watch();

    public SummonOrders.Watch watch() { return watch; }

    @Override
    public @Nullable UUID getOwnerUUID() { return ownerUUID; }

    @Override
    public boolean isAttackable() { return !isShadow() && super.isAttackable(); }

    @Override
    public boolean canBeSeenAsEnemy() { return !isShadow() && super.canBeSeenAsEnemy(); }

    @Override
    public boolean canBeHitByProjectile() { return !isShadow() && super.canBeHitByProjectile(); }


    public SkeletonServant(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public ClashUnit.Rarity getRarity() {
        ClashUnit mob = ClashUnit.of(getOwner());
        if (mob != null){
            return mob.getRarity();
        }
        return ClashUnit.Rarity.UNDEFINED;
    }

    public SkeletonServant(Level level,Entity owner,double x,double y,double z){
        super(CREntities.SKELETON_SERVANT.get(), level);
        this.setOwner(owner);
        this.setPos(x,y,z);
        this.setEvolved(false);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHADOW,false);
        builder.define(WITCH_HEALER,false);
        builder.define(EVO_ARMY,false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("Shadow",entityData.get(SHADOW));
        compound.putBoolean("WitchHealer",entityData.get(WITCH_HEALER));
        if (ownerUUID != null){
            compound.putUUID("Owner", ownerUUID);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        entityData.set(SHADOW,compound.getBoolean("Shadow"));
        entityData.set(WITCH_HEALER,compound.getBoolean("WitchHealer"));
        if (compound.contains("Owner")){
            ownerUUID = compound.getUUID("Owner");
        }
        if (!level().isClientSide()) {
            this.updateEvoArmyFlag();
        }
    }

    @Override
    public void tick() {
        if (!level().isClientSide()){
            this.updateEvoArmyFlag();
            LivingEntity master = getOwner();
            if (hasOwner()) {
                LivingEntity next = SummonOrders.select(this, master);
                if (next != getTarget()) setTarget(next);
            }
            ClashUnit owner = ClashUnit.of(master);
            if (owner != null && getLevel() != owner.getLevel()) {
                setLevel(owner.getLevel());
            }
            if (isShadow() && isAlive() && !(isEvoArmy() && master != null && master.isAlive())) {
                this.setHealth(0);
            }
        } else if (this.isHealer()) {
            float pulse = 0.85F + 0.15F * (float) Math.sin(this.tickCount * 0.18D);
            // 横纵各在“贴模型”基础上再放大 50%（宽 0.55→1.2375），高度再缩短到一半（0.72→1.62→0.81）；
            // 盒底锚在脚底（position() 即脚部），竖向增量全部向上——否则雾气会埋进脚底下的方块里造成穿模
            float halfX = this.getBbWidth() * 1.2375F;
            float halfY = this.getBbHeight() * 0.81F;
            VolumetricVfxRenderer.pushAura(this.getId(),
                    this.position().add(0.0D, halfY, 0.0D),
                    halfX, halfY, halfX, 0.85F * pulse, VolumetricVfxRenderer.VfxPalette.PLUM);
            // 外加升腾的紫色雾气粒子
            if (this.tickCount % 4 == 0 && this.random.nextFloat() < 0.7f) {
                level().addParticle(ParticleTypes.WITCH,
                        this.getRandomX(0.4D), this.getRandomY(), this.getRandomZ(0.4D),
                        0.0D, 0.02D + this.random.nextDouble() * 0.03D, 0.0D);
            }
        }
        super.tick();
    }

    @Override
    protected void triggerPreAnim() {
        this.triggerAnim("attack",attackAnim ? "attack_1" : "attack_2");
        this.attackAnim = !attackAnim;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return entityData.get(SHADOW) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? false : super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource damageSource) {
        if (this.isEvoArmy() && !isShadow() && !damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.setHealth(getMaxHealth());
            this.playSound(CRSoundEvents.SKELETON_SOUL_CHANGE.get());
            this.playSound(CRSoundEvents.SKELETON_SOUL_HORN.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.2D);
            entityData.set(SHADOW, true);
            this.deathTime = 0;
            SquadCombat.onConversion(this);
        }else {
            if (this.entityData.get(WITCH_HEALER) && this.getOwner() instanceof ClashWitch witch && witch.isAlive()){
                // 治疗骷髅阵亡：生成魂烬飞回觉醒女巫身上为其回血（由信标接触时治疗，而非立即治疗）
                this.level().addFreshEntity(new Soulmote(this.level(), witch, this.position(), 6.0f));
            }
            super.die(damageSource);
        }
    }

    @Override
    public @Nullable LivingEntity getOwner() {
        if (ownerUUID == null || !(level() instanceof ServerLevel server)) return null;
        Entity owner = server.getEntity(ownerUUID);
        return owner instanceof LivingEntity living && !(owner instanceof SkeletonServant) ? living : null;
    }

    /** 是否曾归属某个召唤者（孤立护卫判定：主人已死 / 被移除时仍继续战斗）。 */
    public boolean hasOwner() {
        return this.ownerUUID != null;
    }

    @Override
    public boolean canBeSeenByAnyone() {
        return !this.entityData.get(SHADOW) && super.canBeSeenByAnyone();
    }

    @Override
    public boolean isPickable() {
        return !this.isShadow();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.isShadow()){
            super.doPush(entity);
        }else if (entity instanceof SkeletonServant skeleton && skeleton.isShadow()){
            super.doPush(entity);
        }
    }

    @Override
    public boolean isPushedByFluid(FluidType type) {
        return !this.isShadow() && super.isPushedByFluid(type);
    }

    @Override
    public boolean evolved() {
        return isEvoArmy() || super.evolved();
    }

    @Override
    public boolean shouldRenderHud() {
        return !this.isShadow();
    }

    /** 骷髅随从不能自行觉醒，是否表现出觉醒状态完全取决于所属的骷髅将军。 */
    /** 骷髅随从没有英雄形态，不能成为 Heroic。 */
    public boolean isShadow() {return entityData.get(SHADOW);}

    public boolean isEvoArmy(){
        if (level().isClientSide()) {
            return entityData.get(EVO_ARMY);
        }
        if (getOwner() != null && getOwner() instanceof SkeletonGeneral gerry){
            return gerry.isAlive() && gerry.evolved();
        }else
            return false;
    }

    public void setHealer(){
        this.entityData.set(WITCH_HEALER,true);
    }

    public boolean isHealer(){
        return this.entityData.get(WITCH_HEALER);
    }

    @Override
    public Component getTypeName() {
        return Component.translatable(this.isShadow() ? "entity.mineclash.skeleton_shadow" : "entity.mineclash.skeleton");
    }

    public void setOwner(Entity owner) {
        this.ownerUUID = owner.getUUID();
        if (!level().isClientSide()) {
            this.updateEvoArmyFlag();
        }
    }

    private void updateEvoArmyFlag() {
        boolean evoArmy = false;
        Entity owner = this.getOwner();
        if (owner instanceof SkeletonGeneral general) {
            evoArmy = general.isAlive() && general.evolved();
        }
        this.entityData.set(EVO_ARMY, evoArmy);
    }

    /**
     * 召唤物 Goal 结构：目标选择交给 {@link SummonOrders}（只选目标），寻路交给 Goal，两者不抢导航。
     * <ul>
     *   <li>移除随机漫步（MOVE 会与归位 / 攻击抢导航，且会让护卫漫无目的游走）；</li>
     *   <li>{@link FollowSummonerGoal} 仅在无战斗目标时运行，优先级低于攻击 Goal。</li>
     * </ul>
     */
    @Override
    protected void registerCustomGoals() {
        super.registerCustomGoals(); // 保留近战攻击 Goal
        goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        goalSelector.addGoal(3, new FollowSummonerGoal(this, 7.0D, 3.5D, 1.0D));
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isEvoArmy() ? null : super.getDeathSound();
    }

    @Override
    protected void configureAttack(AnimationController<ClashMob> attack) {
        super.configureAttack(attack);
        attack.triggerableAnim("attack_1", RawAnimation.begin().thenPlay("attack_1"));
        attack.triggerableAnim("attack_2", RawAnimation.begin().thenPlay("attack_2"));
    }
}
