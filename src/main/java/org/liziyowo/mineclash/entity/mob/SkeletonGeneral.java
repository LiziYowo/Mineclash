package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.api.CardLevelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;

import java.util.List;

public class SkeletonGeneral extends AbstractClashSkeleton implements HealthLayerHost{
    private static final float DEFAULT_SHIELD_HEALTH = 3.0F;
    private static final RawAnimation SHIELD_BREAK = RawAnimation.begin()
            .then("shield.break", Animation.LoopType.PLAY_ONCE).thenLoop("shield.broken");

    private static final AttributeModifier SHIELD_MODIFIER = new AttributeModifier(ResourceLocation.withDefaultNamespace("shield"), 0.5, AttributeModifier.Operation.ADD_VALUE);

    private static final EntityDataAccessor<Float> SHIELD_HEALTH = SynchedEntityData.defineId(SkeletonGeneral.class, EntityDataSerializers.FLOAT);

    private final HealthLayer shieldLayer = SimpleHealthLayer.shield(
            this::getShieldHealth,
            this::setShieldHealth,
            () -> this.evolved() && !this.isShieldBroken(),
            this::evolved,
            source -> this.evolved() && HealthLayers.defaultCanBlock(source),
            this::onShieldBlock,
            this::onShieldBreak
    );
    private final List<HealthLayer> healthLayers = List.of(shieldLayer);

    private static final String TAG_MINIONS_SPAWNED = "ArmySpawned";

    private boolean attackAnim = true;

    public SkeletonGeneral(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD_HEALTH, DEFAULT_SHIELD_HEALTH);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("ShieldHealth",this.getShieldHealth());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("ShieldHealth")) this.setShieldHealth(compound.getFloat("ShieldHealth"));
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide() && !this.getPersistentData().getBoolean(TAG_MINIONS_SPAWNED)) {
            ServerLevel level = (ServerLevel) level();
            RandomSource random = level.random;
            int count = 15;

            for (int i = 0; i < count; i++) {
                double angle = random.nextDouble() * 2.0f * Math.PI;
                double distance = random.nextDouble() * 3.0f;
                double x = this.getX() + this.getLookAngle().x + distance * Math.cos(angle);
                double z = this.getZ() + this.getLookAngle().z + distance * Math.sin(angle);
                int groundY = level().getHeight(Heightmap.Types.WORLD_SURFACE, (int) x, (int) z);
                double y = groundY;
                if (Math.abs(y-this.getY()) > 8) {
                    y = this.getY();
                }
                SkeletonServant servant = CREntities.SKELETON_SERVANT.get().create(level);
                servant.setPos(x, y, z);
                servant.setOwner(this);
                servant.setEvolved(false);
                CardLevelApi.inherit(this, servant);
                servant.setPersistenceRequired();
                level.addFreshEntity(servant);
            }
            this.getPersistentData().putBoolean(TAG_MINIONS_SPAWNED, true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        AttributeInstance knockback = getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback == null || knockback.hasModifier(SHIELD_MODIFIER.id()) == !isShieldBroken()) return;
        if (isShieldBroken()) knockback.removeModifier(SHIELD_MODIFIER);
        else knockback.addTransientModifier(SHIELD_MODIFIER);
    }

    @Override
    protected void triggerPreAnim() {
        if (this.evolved()){
            this.triggerAnim("attack","attack");
        }else {
            this.triggerAnim("attack",attackAnim ? "attack_1" : "attack_2");
        }
        this.attackAnim = !attackAnim;
    }

    @Override
    public Component getTypeName() {
        return this.evolved() ? Component.translatable("entity.mineclash.skeleton_general") :
                Component.translatable("entity.mineclash.skeleton");
    }

    @Override
    protected double getAttackRange() {
        return this.evolved() ? 1.6D : super.getAttackRange();
    }

    @Override
    protected int getPostAttackTicks() {
        return 5;
    }

    @Override
    public float layerCapacity(HealthLayer layer) {
        return layer == shieldLayer ? DEFAULT_SHIELD_HEALTH : 0;
    }

    public float getShieldHealth() {
        return entityData.get(SHIELD_HEALTH);
    }

    public void setShieldHealth(float amount) {
        entityData.set(SHIELD_HEALTH, amount);
    }

    public void onShieldBlock(DamageSource source) {
        playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F+random.nextFloat()*0.4F);
    }

    public void onShieldBreak(DamageSource source) {
        playSound(CRSoundEvents.GUARD_SHIELD_BREAK.get());
    }

    public boolean isShieldBroken() {
        return this.getShieldHealth() <= 0.0F;
    }

    @Override
    public List<HealthLayer> healthLayers() {
        return healthLayers;
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.GUARD_ATTACK.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.GUARD_STEP.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.evolved() ? CRSoundEvents.GENERAL_DEATH.get() : super.getDeathSound();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this,"shield",this::shieldController));
    }
    @Override
    protected void configureAttack(AnimationController<ClashMob> attack) {
        super.configureAttack(attack);
        attack.triggerableAnim("evo_attack", RawAnimation.begin().thenPlay("attack"));
        attack.triggerableAnim("attack_1", RawAnimation.begin().thenPlay("attack_1"));
        attack.triggerableAnim("attack_2", RawAnimation.begin().thenPlay("attack_2"));
    }

    private <T extends GeoAnimatable> PlayState shieldController(AnimationState<T> state) {
        return isShieldBroken() ? state.setAndContinue(SHIELD_BREAK) : PlayState.STOP;
    }
}
