package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.api.CardLevelApi;
import org.liziyowo.mineclash.entity.ai.RangedAttackGoal;
import org.liziyowo.mineclash.entity.ai.SummonOrders;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TargetMotionTracker;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinitions;
import org.liziyowo.mineclash.entity.projectile.MagicBall;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public class ClashWitch extends ClashMob implements HealthLayerHooks {

    private static final EntityDataAccessor<Integer> ATTACK_TICK = SynchedEntityData.defineId(ClashWitch.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> HEAL_AURA = SynchedEntityData.defineId(ClashWitch.class, EntityDataSerializers.INT);

    public static final int HEAL_AURA_TICKS = 20;

    private int spawnCount = 0;

    private int spawnTicks = 120;

    private boolean charging = false;

    private Vec3 chargeOrbAnchor = null;

    private int preSpawnTicks = 0;

    private int attackAnimationTicks = 0;

    private int summonAnimationTicks = 0;

    private int summonSpawnTicks = 0;

    private static final int SUMMON_COUNT = 4;

    private static final int SUMMON_INTERVAL = 140;

    private static final int NO_TARGET_CAP = 120;

    private static final int SUMMON_CHARGE_TICKS = 10;

    private static final int PRE_SPAWN_TICK = 20;

    /** attack / summon 动画在动画文件里都是 1.0833 秒，约 22 tick。 */
    private static final int ACTION_ANIMATION_TICKS = 22;

    private static final double SPAWN_RING_RADIUS = 2.0D;
    private static final double LAUNCH_FORWARD_RATIO = 0.2D;
    private static final double LAUNCH_HEIGHT_RATIO = 0.55D;
    private static final double AIM_HEIGHT_RATIO = 0.6D;

    private final TargetMotionTracker targetMotionTracker = new TargetMotionTracker();

    public ClashWitch(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public ResourceLocation excessLayerId() {
        return HealthLayerDefinitions.WITCH_EXCESS;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1,new RangedAttackGoal<ClashWitch>(this, this::interactionRange,
                this::interactionRange, 14, 4, 4, 1.2d){
            @Override
            public boolean canUse() {
                return super.canUse() && preSpawnTicks<=0;
            }

            @Override
            public void onAttackStart() {
                mob.stopTriggeredAnim("attack",null);
                mob.triggerAnim("attack","attack");
                mob.startCharge();
                mob.attackAnimationTicks = ACTION_ANIMATION_TICKS;
            }

            @Override
            protected void handleIdle(LivingEntity target) {
                if (mob.isSummoning() || mob.isSummonQueued()) {
                    mob.getNavigation().stop();
                    return;
                }
                super.handleIdle(target);
            }

            @Override
            protected void performAttack(LivingEntity target) {
                double flightTicks = mob.estimateMagicBallFlightTicks(target);
                RangedAttackProfile profile = RangedAttackProfile.builder(TrajectoryMode.STRAIGHT)
                        // 手掌大致位于身前 1/5 身高、0.55 倍身高高度处。
                        .launchPoint(RangedAttackProfile.LaunchPoint.feet(
                                mob.getBbHeight() * LAUNCH_FORWARD_RATIO,
                                mob.getBbHeight() * LAUNCH_HEIGHT_RATIO))
                        .aim(AimMode.LEAD_BY_FLIGHT, target.getBbHeight() * AIM_HEIGHT_RATIO)
                        .straightFlightTicks(flightTicks)
                        .speed(3.0D)
                        .build();
                RangedAttackService.fireProjectile(mob.level(), mob, target, profile,
                        mob.targetMotionTracker.getMotion(),
                        (level, shooter, launch) -> {
                            MagicBall ball = new MagicBall(shooter, launch.velocity(), level);
                            ball.setDamage((float) shooter.getAttributeValue(Attributes.ATTACK_DAMAGE));
                            ball.setSplashRadius(1.2f);
                            return ball;
                        });
                mob.playSound(mob.evolved() ? CRSoundEvents.EVOLVED_WITCH_ATTACK.get() : CRSoundEvents.WITCH_ATTACK.get());
                mob.stopCharge();
            }

            @Override
            protected void onWindupCancelled() {
                mob.stopCharge();
            }
        });
        super.registerGoals();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACK_TICK,0);
        builder.define(HEAL_AURA,0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("SpawnCount",this.spawnCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.spawnCount = compound.getInt("SpawnCount");
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()){
            if (!this.isAlive()) {
                charging = false;
            }
            if (charging) {
                this.entityData.set(ATTACK_TICK, Math.min(20, this.entityData.get(ATTACK_TICK) + 1));
                if (this.entityData.get(ATTACK_TICK) >= 18) {
                    charging = false;
                }
            } else if (this.entityData.get(ATTACK_TICK) > 0) {
                this.entityData.set(ATTACK_TICK, Math.max(0, this.entityData.get(ATTACK_TICK) - 2));
            }

            if (this.entityData.get(HEAL_AURA) > 0) {
                this.entityData.set(HEAL_AURA, this.entityData.get(HEAL_AURA) - 1);
            }

            if (preSpawnTicks > 0) {
                preSpawnTicks--;
                ServerLevel serverLevel = (ServerLevel) this.level();
                double spread = this.getBbWidth() * 0.6D;
                serverLevel.sendParticles(ParticleTypes.SOUL,
                        this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                        3 + this.random.nextInt(4),
                        spread, this.getBbHeight() * 0.45D, spread,
                        0.02D);
                for (int i = 0; i < SUMMON_COUNT; i++){
                    Vec3 pos = skeletonSpawnPos(i);
                    serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                            pos.x, pos.y + 0.1D, pos.z,
                            1 + this.random.nextInt(2),
                            0.35D, 0.3D, 0.35D,
                            0.04D);
                }
            }
        } else {
            int at = getAttackTick();
            if (at > 0) {
                float p = Mth.clamp(at / 14.0F, 0.0F, 1.0F);
                // 优先用渲染器每帧写回的动画后左手掌坐标；取不到（如首帧）时退回固定估算点
                Vec3 anchor = this.chargeOrbAnchor != null ? this.chargeOrbAnchor : palmAnchor(1.0F);
                VolumetricVfxRenderer.pushOrb(getId(),
                        new VolumetricVfxRenderer.OrbVolume(anchor, 0.07F + 0.14F * p, 0.22F + 0.65F * p, p, 1.0F, VolumetricVfxRenderer.VfxPalette.evolved(this.evolved())));
            } else {
                this.chargeOrbAnchor = null; // 非蓄力时清掉，避免离屏一帧后用陈旧坐标
            }
            int aura = getHealAuraTicks();
            if (aura > 0) {
                float progress = 1.0F - aura / (float) HEAL_AURA_TICKS; // 0→1
                float fade = Mth.clamp(progress / 0.3F, 0.0F, 1.0F)
                        * Mth.clamp((1.0F - progress) / 0.3F, 0.0F, 1.0F);
                float pulse = 0.85F + 0.15F * (float) Math.sin(this.tickCount * 0.2D);
                float halfX = this.getBbWidth() * 1.2375F;
                float halfY = this.getBbHeight() * 0.81F;
                VolumetricVfxRenderer.pushAura(getId(),
                        this.position().add(0.0D, halfY, 0.0D),
                        halfX, halfY, halfX, 0.85F * fade * pulse, VolumetricVfxRenderer.VfxPalette.PLUM);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.targetMotionTracker.sample(this.getTarget(), this.tickCount);
    }

    /**
     * 按魔法球的实际加速模型估算飞行 tick 数，并迭代加上目标水平移动的提前量。
     */
    private double estimateMagicBallFlightTicks(LivingEntity target) {
        double height = this.getBbHeight();
        Vec3 look = this.getLookAngle();
        double forward = height * LAUNCH_FORWARD_RATIO;
        Vec3 launch = new Vec3(
                this.getX() + look.x * forward,
                this.getY() + height * LAUNCH_HEIGHT_RATIO,
                this.getZ() + look.z * forward);
        Vec3 motion = this.targetMotionTracker.getMotion();
        double aimHeight = target.getBbHeight() * AIM_HEIGHT_RATIO;
        Vec3 aim = target.position().add(0.0D, aimHeight, 0.0D);
        double ticks = 0.0D;
        for (int i = 0; i < 4; i++) {
            double distance = launch.distanceTo(aim);
            ticks = MagicBall.estimateFlightTicks(distance);
            aim = target.position().add(motion.scale(ticks)).add(0.0D, aimHeight, 0.0D);
        }
        return Math.max(1.0D, ticks);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()){
            if (this.attackAnimationTicks > 0){
                this.attackAnimationTicks--;
            }
            if (this.summonAnimationTicks > 0){
                this.summonAnimationTicks--;
            }
            if (this.summonSpawnTicks > 0){
                this.summonSpawnTicks--;
                if (this.summonSpawnTicks == 0){
                    this.spawnSummonedSkeletons();
                }
            }
            if (this.isAlive()){
                spawnTicks++;
            }
            if (isAlive() && SummonOrders.legal(this, getTarget())){
                if (!this.isSummoning() && this.attackAnimationTicks <= 0 && this.isSummonQueued()){
                    this.startSummonAnimation();
                }
            } else {
                if (spawnTicks > NO_TARGET_CAP){
                    spawnTicks = NO_TARGET_CAP;
                }
            }
        }
    }

    private boolean isSummoning() {
        return this.summonAnimationTicks > 0 || this.summonSpawnTicks > 0;
    }

    private boolean isSummonQueued() {
        return isAlive() && SummonOrders.legal(this, getTarget())
                && !this.isSummoning()
                && this.spawnTicks >= SUMMON_INTERVAL - SUMMON_CHARGE_TICKS;
    }

    private void startSummonAnimation() {
        this.spawnTicks = 0;
        this.summonAnimationTicks = ACTION_ANIMATION_TICKS;
        this.summonSpawnTicks = SUMMON_CHARGE_TICKS;
        this.preSpawnTicks = PRE_SPAWN_TICK;
        this.stopTriggeredAnim("attack", null);
        this.triggerAnim("attack", this.random.nextBoolean() ? "summon_1" : "summon_2");
    }

    private void spawnSummonedSkeletons() {
        if (!isAlive() || !SummonOrders.legal(this, getTarget())) {
            return;
        }
        for (int i = 0; i < SUMMON_COUNT; i++){
            Vec3 pos = skeletonSpawnPos(i);
            SkeletonServant skeleton = new SkeletonServant(level(), this, pos.x, pos.y, pos.z);
            if (this.evolved() && spawnCount < 1) skeleton.setHealer();
            CardLevelApi.inherit(this, skeleton);
            skeleton.playAmbientSound();
            level().addFreshEntity(skeleton);
        }
        this.playSound(this.evolved() ? CRSoundEvents.EVOLVED_WITCH_SUMMON.get() : CRSoundEvents.WITCH_SUMMON.get());
        spawnCount++;
    }

    public void startCharge() {
        charging = true;
        this.entityData.set(ATTACK_TICK, 0);
    }

    public void stopCharge() {
        charging = false;
    }

    public int getAttackTick() {
        return this.entityData.get(ATTACK_TICK);
    }

    public void setChargeOrbAnchor(Vec3 anchor) {
        this.chargeOrbAnchor = anchor;
    }

    public int getHealAuraTicks() {
        return this.entityData.get(HEAL_AURA);
    }

    private Vec3 palmAnchor(float partialTick) {
        Vec3 ep = this.getPosition(partialTick);
        Vec3 f = this.getLookAngle();
        f = new Vec3(f.x, 0.0D, f.z).normalize();
        Vec3 left = new Vec3(f.z, 0.0D, -f.x);
        return ep.add(0.0D, 1.30D, 0.0D).add(f.scale(0.45D)).add(left.scale(0.40D));
    }

    private Vec3 skeletonSpawnPos(int index){
        double rad = Math.toRadians(this.getYRot() + 45.0f + index * 90.0f);
        return new Vec3(
                this.getX() - Math.sin(rad) * SPAWN_RING_RADIUS,
                this.getY(),
                this.getZ() + Math.cos(rad) * SPAWN_RING_RADIUS);
    }

    @Override
    public void onHealed(float amount) {
        // 受到治疗：触发身体周围的萦绕体积雾（20 tick，客户端淡入淡出）
        if (amount > 0.0F && this.isAlive() && !this.level().isClientSide()) {
            this.entityData.set(HEAL_AURA, HEAL_AURA_TICKS);
        }
    }

    @Override
    protected SoundEvent getAttackSound() {
        return null;
    }

    @Override
    protected SoundEvent getHitSound() {
        return null;
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.WITCH_STEP.get();
    }

    @Override
    protected void configureAttack(AnimationController<ClashMob> attack) {
        super.configureAttack(attack);
        attack.triggerableAnim("summon_1", RawAnimation.begin().thenPlay("summon_1"));
        attack.triggerableAnim("summon_2", RawAnimation.begin().thenPlay("summon_2"));
    }
}
