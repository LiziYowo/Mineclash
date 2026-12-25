package org.liziyowo.mineclash.entity.mob;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinitions;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;

public class SkeletonGeneral extends AbstractClashSkeleton implements HealthLayerHooks {

    private static final String TAG_MINIONS_SPAWNED = "ArmySpawned";

    private boolean attackAnim = true;

    public SkeletonGeneral(EntityType<? extends AbstractClashSkeleton> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getPostAttackTicks() {
        return 5;
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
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
                servant.setLevel(this.getLevel());
                servant.setPersistenceRequired();
                level.addFreshEntity(servant);
            }
            this.getPersistentData().putBoolean(TAG_MINIONS_SPAWNED, true);
        }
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
    public boolean shouldHaveShield() {
        return this.evolved();
    }

    @Override
    public ResourceLocation shieldLayerId() {
        return HealthLayerDefinitions.SKELETON_GENERAL_SHIELD;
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
    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        state.getController().triggerableAnim("evo_attack", RawAnimation.begin().thenPlay("attack"));
        state.getController().triggerableAnim("attack_1", RawAnimation.begin().thenPlay("attack_1"));
        state.getController().triggerableAnim("attack_2",RawAnimation.begin().thenPlay("attack_2"));
        return super.attackController(state);
    }

    private <T extends GeoAnimatable> PlayState shieldController(AnimationState<T> state) {
        if (HealthLayers.isLayerBroken(this, HealthLayerDefinitions.SKELETON_GENERAL_SHIELD)){
            state.setAnimation(RawAnimation.begin().then("shield.break", Animation.LoopType.PLAY_ONCE).thenLoop("shield.broken"));
        }
        return PlayState.CONTINUE;
    }
}
