package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.api.CardLevelApi;
import org.liziyowo.mineclash.entity.ai.RangedAttackGoal;
import org.liziyowo.mineclash.api.TroopStats;
import org.liziyowo.mineclash.entity.ai.SummonOrders;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;
import org.liziyowo.mineclash.entity.projectile.MagicBall;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.List;

public class ClashWitch extends ClashMob implements HealthLayerHost {

    private static final EntityDataAccessor<Float> EXTRA_HEALTH = SynchedEntityData.defineId(ClashWitch.class, EntityDataSerializers.FLOAT);
    private static final float EXTRA_HEALTH_CAP = 0.75F;
    private final HealthLayer overflowLayer = SimpleHealthLayer.overflow(
            this::getExtraHealth,
            () -> this.getMaxHealth() * EXTRA_HEALTH_CAP,
            this::setExtraHealth
    );
    private final List<HealthLayer> healthLayers = List.of(overflowLayer);

    private static final EntityDataAccessor<Integer> ATTACK_TICK = SynchedEntityData.defineId(ClashWitch.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> HEAL_AURA = SynchedEntityData.defineId(ClashWitch.class, EntityDataSerializers.INT);

    public static final int HEAL_AURA_TICKS = 20;

    private int spawnCount = 0;

    private int spawnTicks = 120;

    private boolean charging = false;

    private Vec3 chargeOrbAnchor = null;

    private int preSpawnTicks = 0;

    private static final int SUMMON_COUNT = 4;

    private static final int SUMMON_INTERVAL = 140;

    private static final int NO_TARGET_CAP = 120;

    private static final int SUMMON_CHARGE_TICKS = 10;

    private static final int PRE_SPAWN_TICK = 20;

    private static final double SPAWN_RING_RADIUS = 2.0D;
    private static final RangedAttackProfile RANGED_PROFILE = RangedAttackProfile.builder(TrajectoryMode.STRAIGHT)
            .launchPoint(RangedAttackProfile.LaunchPoint.feet(0.5D, 0.5D))
            .aim(AimMode.CURRENT, 0.5D)
            .speed(3.0D)
            .build();

    public ClashWitch(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, TroopStats.WITCH.health())
                .add(Attributes.MOVEMENT_SPEED,0.2D)
                .add(Attributes.ATTACK_DAMAGE, TroopStats.WITCH.damage())
                .add(Attributes.KNOCKBACK_RESISTANCE,0.5D)
                .add(Attributes.STEP_HEIGHT,1.0D);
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
    protected void registerGoals() {
        goalSelector.addGoal(1,new RangedAttackGoal<ClashWitch>(this, TroopStats.WITCH.range(), 14,4,4,1.2d){
            @Override
            public boolean canUse() {
                return super.canUse() && preSpawnTicks<=0;
            }

            @Override
            public void onAttackStart() {
                mob.stopTriggeredAnim("attack",null);
                mob.triggerAnim("attack","attack");
                mob.startCharge();
            }

            @Override
            protected void performAttack(LivingEntity target) {
                RangedAttackService.fireProjectile(mob.level(), mob, target, RANGED_PROFILE,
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
        builder.define(EXTRA_HEALTH,0f);
        builder.define(ATTACK_TICK,0);
        builder.define(HEAL_AURA,0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("ExtraHealth",getExtraHealth());
        compound.putInt("SpawnCount",this.spawnCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setExtraHealth(compound.getFloat("ExtraHealth"));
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
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()){
            if (this.isAlive()){
                spawnTicks++;
            }
            if (isAlive() && SummonOrders.legal(this, getTarget())) {
                if (spawnTicks == SUMMON_INTERVAL - SUMMON_CHARGE_TICKS){
                    preSpawnTicks = PRE_SPAWN_TICK;
                    this.stopTriggeredAnim("attack",null);
                    this.triggerAnim("attack",random.nextBoolean()? "summon_1" : "summon_2");
                }
                if (spawnTicks >= SUMMON_INTERVAL){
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
                    spawnTicks = 0;
                }
            } else {
                if (spawnTicks > NO_TARGET_CAP){
                    spawnTicks = NO_TARGET_CAP;
                }
            }
        }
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
    public void heal(float healAmount) {
        // 受到治疗：触发身体周围的萦绕体积雾（20 tick，客户端淡入淡出）
        if (healAmount > 0.0F && this.isAlive() && !this.level().isClientSide()) {
            this.entityData.set(HEAL_AURA, HEAL_AURA_TICKS);
        }
        float postHealth = this.getHealth() + healAmount;
        if (postHealth > this.getMaxHealth()){
            setExtraHealth(postHealth-getMaxHealth());
        }
        super.heal(healAmount);
    }

    @Override
    public float getHealth() {
        return super.getHealth()+getExtraHealth();
    }

    public float getExtraHealth() {
        return this.entityData.get(EXTRA_HEALTH);
    }

    public void setExtraHealth(float amount) {
        this.entityData.set(EXTRA_HEALTH,Math.min(amount,getMaxHealth()*EXTRA_HEALTH_CAP));
    }

    @Override
    public List<HealthLayer> healthLayers() {
        return healthLayers;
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
