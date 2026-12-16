package org.liziyowo.mineclash.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.BallisticConstraint;
import org.liziyowo.mineclash.combat.BallisticPhysics;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.network.CameraShakePayload;
import org.liziyowo.mineclash.network.ShockwavePayload;
import org.liziyowo.mineclash.util.SplashUtils;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;

import java.util.EnumSet;
import java.util.List;

public class MegaKnight extends ClashMob{
    private GenericAttackGoal meleeGoal;
    private static final EntityDataAccessor<Boolean> JUMPING = SynchedEntityData.defineId(MegaKnight.class, EntityDataSerializers.BOOLEAN);
    private int attackCounts = 0;
    private static final RangedAttackProfile JUMP_PROFILE = RangedAttackProfile.builder(TrajectoryMode.BALLISTIC)
            .launchPoint(RangedAttackProfile.LaunchPoint.feet(0.0D, 0.0D))
            .aim(AimMode.CURRENT, 0.0D)
            .ballistic(new RangedAttackProfile.BallisticParameters(
                    BallisticPhysics.living(0.08D),
                    new BallisticConstraint.ArcHeuristic(0.8D, 0.65D, 1.0D, 10.0D, 60.0D),
                    0.5D,
                    1
            ))
            .build();
    public MegaKnight(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 160.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.20D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.LEGENDARY;
    }

    @Override
    public boolean evolvable() {
        return true;
    }

    @Override
    protected void registerGoals() {
        meleeGoal = new GenericAttackGoal<>(this,1.2D,10,12,12,1.2D){
            @Override
            public boolean canUse() {
                return super.canUse() && !mob.entityData.get(MegaKnight.JUMPING);
            }
            @Override
            public void onAttackStart() {
                if (mob.evolved() && attackCounts%2==0){
                    this.mob.triggerAnim("attack","uppercut");
                }else {
                    this.mob.triggerAnim("attack","attack");
                }
            }
            @Override
            protected void performAttack(LivingEntity target) {
                float splashRadius = 1.3F;
                SplashUtils.forEachInSphere(mob.level(), target.getBoundingBox().getCenter(), splashRadius,
                        entity -> !entity.isAlliedTo(mob) && !entity.is(mob),
                        entity -> {
                            if (mob.doHurtTarget(entity) && entity == target) {
                                if (mob.evolved() && mob.attackCounts % 2 == 0) {
                                    Vec3 vec = entity.position().subtract(mob.position()).normalize().scale(1.2d);
                                    entity.setDeltaMovement(vec.x, 0.8d, vec.z);
                                }
                            }
                        });
                mob.attackCounts++;
            }
        };
        goalSelector.addGoal(0, new JumpAttackGoal(this));
        goalSelector.addGoal(1, meleeGoal);
        goalSelector.addGoal(2,new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(3,new RandomStrollGoal(this,1.0D));
        goalSelector.addGoal(4,new RandomLookAroundGoal(this));
        targetSelector.addGoal(0, new HurtByTargetGoal(this));
        super.registerGoals();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JUMPING, false);
    }

    @Override
    protected SoundEvent getStepSound() {
        return this.evolved() ? CRSoundEvents.KNIGHT_STEP.get() : CRSoundEvents.EVOLVED_MEGA_KNIGHT_STEP.get();
    }

    @Override
    protected SoundEvent getAttackSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_MEGA_KNIGHT_ATTACK.get() : CRSoundEvents.MEGA_KNIGHT_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_MEGA_KNIGHT_HIT.get() : CRSoundEvents.MEGA_KNIGHT_HIT.get();
    }

    protected  <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        if (this.entityData.get(JUMPING)) {
            state.setAnimation(RawAnimation.begin().thenPlay("jump_ready").thenLoop("jump"));
        }else super.mainController(state);
        return PlayState.CONTINUE;
    }

    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        state.getController().triggerableAnim("attack",RawAnimation.begin().thenPlay("attack"));
        state.getController().triggerableAnim("uppercut",RawAnimation.begin().thenPlay("uppercut"));
        state.getController().triggerableAnim("jump_end",RawAnimation.begin().thenPlay("jump_end"));
        return PlayState.STOP;
    }

    static class JumpAttackGoal extends Goal {
        MegaKnight megaKnight;
        LivingEntity target;
        LivingEntity currentTarget;
        AttackState state = AttackState.PRE_ATTACK;
        float splashRadius = 2.2f;
        int tickCounts = 0;
        int postAttackTicks = 0;

        public JumpAttackGoal(MegaKnight megaKnight) {
            this.megaKnight = megaKnight;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK,Flag.JUMP));
        }

        public enum AttackState {
            PRE_ATTACK,
            POST_ATTACK
        }

        @Override
        public boolean canUse() {
            target = this.megaKnight.getTarget();
            if (target != null && target.isAlive()) {
                if (!megaKnight.onGround())return false;
                if (megaKnight.meleeGoal.isAttacking())return false;
                double distance = megaKnight.distanceTo(target);
                double dy = Math.abs(megaKnight.getY() - target.getY());
                if(target.onGround()){
                    return distance <= 11.0 && distance >= 7.0;
                }else {
                    return (distance <= 11.0 && distance >= 7.0) || (dy >= 3.5d && dy <= 5.5d);
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return (target != null && target.isAlive() && state == AttackState.PRE_ATTACK)
                    || (state == AttackState.POST_ATTACK && postAttackTicks>0);
        }

        @Override
        public void tick() {
            super.tick();
            if (target == null) return;
            megaKnight.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (state == AttackState.PRE_ATTACK){
                if (tickCounts++ == 0) {
                    megaKnight.playSound(megaKnight.evolved() ? CRSoundEvents.EVOLVED_MEGA_KNIGHT_PREPARE.get() : CRSoundEvents.MEGA_KNIGHT_PREPARE.get(),
                            1.0f,1.0f);
                }
                if (tickCounts == 20) {
                    currentTarget = target;
                    if (megaKnight.isPassenger()){
                        megaKnight.removeVehicle();
                    }
                    RangedAttackService.launch(megaKnight, target, JUMP_PROFILE, launch -> {
                        megaKnight.setDeltaMovement(launch.velocity());
                        megaKnight.setOnGround(false);
                        megaKnight.getNavigation().stop();
                    });
                    megaKnight.playSound(megaKnight.evolved() ? CRSoundEvents.EVOLVED_MEGA_KNIGHT_JUMP.get() : CRSoundEvents.MEGA_KNIGHT_JUMP.get(),
                            1.0f,1.0f);
                }
                if (tickCounts >= 25) {
                    if ((megaKnight.onGround() && currentTarget.onGround()) || (megaKnight.getBoundingBox().intersects(currentTarget.getBoundingBox()) && !target.onGround())) {
                        ServerLevel level = (ServerLevel) megaKnight.level();
                        SplashUtils.forEachInCylinder(level, megaKnight.getBoundingBox().getCenter(),
                                splashRadius, splashRadius,
                                entity -> !entity.isAlliedTo(megaKnight) && !entity.is(megaKnight),
                                entity -> {
                                    float amount = (float) (megaKnight.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2.0f);
                                    if (entity instanceof ServerPlayer player) {
                                        player.disableShield();
                                        CameraShakePayload.sendToPlayer(player, 10.0F, 20);
                                    }
                                    entity.hurt(CRDamageSources.heavyAttack(megaKnight), amount);
                                });
                        state = AttackState.POST_ATTACK;
                        postAttackTicks = 20;
                        megaKnight.entityData.set(JUMPING,false);
                        megaKnight.triggerAnim("attack","jump_end");
                        if (megaKnight.onGround()) {
                            BlockPos center = megaKnight.blockPosition().below();
                            BlockState state = level.getBlockState(center);
                            for(int i = 0; i < 150; i++){
                                double angle = level.random.nextDouble() * Math.PI * 2;
                                double radius = level.random.nextDouble() * splashRadius;
                                double x = megaKnight.getX() + Math.cos(angle) * radius;
                                double z = megaKnight.getZ() + Math.sin(angle) * radius;
                                level.sendParticles(
                                        new BlockParticleOption(
                                                ParticleTypes.BLOCK,
                                                state
                                        ),
                                        x,
                                        megaKnight.getY(),
                                        z,
                                        1,
                                        0.1,
                                        0.1,
                                        0.1,
                                        0.1
                                );
                            }
                            PacketDistributor.sendToPlayersTrackingEntityAndSelf(megaKnight,
                                    new ShockwavePayload(
                                            (float) megaKnight.getX(),
                                            (float) megaKnight.getY(),
                                            (float) megaKnight.getZ(),
                                            splashRadius,
                                            24));
                        }
                        if (megaKnight.evolved()) {
                            megaKnight.playSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_LAND.get(),1.0f,1.0f);
                            megaKnight.playSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_HEAVY_HIT.get(),
                                    1.0f, 0.8f + megaKnight.random.nextFloat() * 0.4f);
                        }
                        else {
                            megaKnight.playSound(CRSoundEvents.MEGA_KNIGHT_HEAVY_HIT.get(),
                                    1.0f, 0.8f + megaKnight.random.nextFloat() * 0.4f);
                        }
                    }
                }
            }
            if (state == AttackState.POST_ATTACK){
                postAttackTicks--;
            }
        }

        @Override
        public void start() {
            super.start();
            megaKnight.entityData.set(JUMPING,true);
            tickCounts = 0;
            postAttackTicks = 0;
            state = AttackState.PRE_ATTACK;
        }

        @Override
        public void stop() {
            super.stop();
            megaKnight.entityData.set(JUMPING,false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
