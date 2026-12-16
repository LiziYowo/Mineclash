package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.util.MobUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;

public class KnightZombie extends Zombie {
    /*
      https://clashroyale.fandom.com/wiki/Knight
      https://clashroyale.fandom.com/wiki/Knight/Evolution
     */
    private static final EntityDataAccessor<Boolean> EVOLVED = SynchedEntityData.defineId(KnightZombie.class, EntityDataSerializers.BOOLEAN);

    public KnightZombie(EntityType<? extends Zombie> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 70.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 5.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE,0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.20D);
    }

    @Override
    protected void addBehaviourGoals() {
        this.goalSelector.addGoal(2, new GenericAttackGoal<>(this, 1.2D, 3, 4, 5, 1.0D));
        this.goalSelector.addGoal(6, new MoveThroughVillageGoal(this, 1.0, true, 4, this::canBreakDoors));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(ZombifiedPiglin.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Turtle.class, 10, true, false, Turtle.BABY_ON_LAND_SELECTOR));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(EVOLVED,false);
        super.defineSynchedData(builder);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        compound.putBoolean("Evolved",entityData.get(EVOLVED));
        super.addAdditionalSaveData(compound);
    }

    @Override
    protected Component getTypeName() {
        return entityData.get(EVOLVED) ? Component.translatable("entity.undeadexpand.evolved_knight_zombie") : Component.translatable("entity.undeadexpand.knight_zombie");
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        entityData.set(EVOLVED,compound.getBoolean("Evolved"));
        super.readAdditionalSaveData(compound);
    }

    public float getHurtModifier() {
        if (entityData.get(EVOLVED) && MobUtils.isMoving(this)){
            playSound(CRSoundEvents.KNIGHT_SHIELD.get());
            return 0.4f;
        }
        return 1.0f;
    }

    @Override
    public int getCurrentSwingDuration() {
        return 12;
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {}

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        entityData.set(EVOLVED,random.nextFloat() < switch (level().getDifficulty()){
            case EASY -> 0.01F;
            case HARD -> 0.1F;
            default -> 0.05F;
        });
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }
}
