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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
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
import org.liziyowo.mineclash.card.CardDefinition;
import org.liziyowo.mineclash.card.CardDeploymentGroup;
import org.liziyowo.mineclash.card.CardSummonAware;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;
import org.liziyowo.mineclash.entity.ai.SummonOrders;
import org.liziyowo.mineclash.network.CameraShakePayload;
import org.liziyowo.mineclash.network.ShockwavePayload;
import org.liziyowo.mineclash.util.SplashUtils;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;

import java.util.EnumSet;

public class MegaKnight extends ClashMob implements CardSummonAware {
    private static final RawAnimation JUMP_ANIMATION = RawAnimation.begin().thenPlay("jump_ready").thenLoop("jump");
    private static final float SPAWN_DAMAGE_MULTIPLIER = 1.6F;
    private static final double SPAWN_SLAM_RADIUS = 2.2D;
    private static final double SPAWN_KNOCKBACK = 0.6D;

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

    @Override
    protected void registerGoals() {
        meleeGoal = new GenericAttackGoal<>(this, this::interactionRange,
                () -> this.getBbHeight() * 0.75D, 10, 12, 12, 1.2D){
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
                        mob.getBbHeight() * 0.75D,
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

    /** 被卡牌召唤时的登场伤害：360 度范围伤害、击退、尘埃和冲击波。 */
    @Override
    public void onCardSummoned(ServerPlayer caster, CardDefinition definition, CardDeploymentGroup group) {
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        float damage = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * SPAWN_DAMAGE_MULTIPLIER);
        SplashUtils.forEachInCylinder(serverLevel, this.getBoundingBox().getCenter(),
                SPAWN_SLAM_RADIUS, SPAWN_SLAM_RADIUS, this.getBbHeight() * 0.75D,
                entity -> !entity.isAlliedTo(this) && !entity.is(this),
                entity -> {
                    if (entity instanceof ServerPlayer serverPlayer) {
                        CameraShakePayload.sendToPlayer(serverPlayer, 10.0F, 20);
                    }
                    if (entity.hurt(CRDamageSources.heavyAttack(this), damage)) {
                        double dx = this.getX() - entity.getX();
                        double dz = this.getZ() - entity.getZ();
                        if (dx * dx + dz * dz > 1.0E-4D) {
                            entity.knockback(SPAWN_KNOCKBACK, dx, dz);
                        }
                    }
                });

        BlockPos ground = this.blockPosition().below();
        BlockState blockState = serverLevel.getBlockState(ground);
        if (!blockState.isAir()) {
            for (int i = 0; i < 150; i++) {
                double angle = serverLevel.random.nextDouble() * Math.PI * 2.0D;
                double radius = serverLevel.random.nextDouble() * SPAWN_SLAM_RADIUS;
                double x = this.getX() + Math.cos(angle) * radius;
                double z = this.getZ() + Math.sin(angle) * radius;
                serverLevel.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                        x, this.getY(), z, 1, 0.1D, 0.1D, 0.1D, 0.1D);
            }
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(this,
                new ShockwavePayload(
                        (float) this.getX(),
                        (float) this.getY(),
                        (float) this.getZ(),
                        (float) SPAWN_SLAM_RADIUS,
                        24));
        this.triggerAnim("attack", "jump_end");
        if (this.evolved()) {
            this.playSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_LAND.get(), 1.0F, 1.0F);
            this.playSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_HEAVY_HIT.get(), 1.0F,
                    0.8F + this.random.nextFloat() * 0.4F);
        } else {
            this.playSound(CRSoundEvents.MEGA_KNIGHT_HEAVY_HIT.get(), 1.0F,
                    0.8F + this.random.nextFloat() * 0.4F);
        }
    }

    @Override
    protected <T extends GeoAnimatable> PlayState mainController(AnimationState<T> state) {
        return entityData.get(JUMPING) ? state.setAndContinue(JUMP_ANIMATION) : super.mainController(state);
    }

    @Override
    protected void configureAttack(AnimationController<ClashMob> attack) {
        super.configureAttack(attack);
        attack.triggerableAnim("uppercut", RawAnimation.begin().thenPlay("uppercut"));
        attack.triggerableAnim("jump_end", RawAnimation.begin().thenPlay("jump_end"));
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
                if (!SummonOrders.legal(megaKnight, target)) return false;
                if (!megaKnight.onGround())return false;
                if (megaKnight.meleeGoal.isAttacking())return false;
                double dh = megaKnight.position().subtract(target.position()).horizontalDistance();
                double dy = megaKnight.getY() - target.getY();
                return dh <= 11.0d && dh >= 7.0d && dy < 3.5d;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            // Once in flight, finish the landing. Before launch, honour target changes.
            return (target != null && state == AttackState.PRE_ATTACK && (tickCounts >= 20
                    || target == megaKnight.getTarget() && SummonOrders.legal(megaKnight, target)))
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
                    if (megaKnight.onGround() || (megaKnight.getBoundingBox().intersects(currentTarget.getBoundingBox()) && !target.onGround())) {
                        ServerLevel level = (ServerLevel) megaKnight.level();
                        SplashUtils.forEachInCylinder(level, megaKnight.getBoundingBox().getCenter(),
                                splashRadius, splashRadius,
                                megaKnight.getBbHeight() * 0.75D,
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
