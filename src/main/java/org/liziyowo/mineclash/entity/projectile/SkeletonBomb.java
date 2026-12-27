package org.liziyowo.mineclash.entity.projectile;

import org.liziyowo.mineclash.util.SplashUtils;
import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.combat.BallisticConstraint;
import org.liziyowo.mineclash.combat.BallisticPhysics;
import org.liziyowo.mineclash.combat.BallisticsUtils;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.RangedLaunch;
import org.liziyowo.mineclash.combat.TrajectoryMode;
import org.liziyowo.mineclash.unit.ClashUnit;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 炸弹人抛出的炸弹。
 *
 * <p>炸弹按抛物线飞行，砸到地面（方块）时引爆，对范围内生物造成溅射伤害。
 * 觉醒炸弹人抛出的炸弹还会在方块上弹跳，每次弹跳都会再次引爆：
 * 弹跳保留落地瞬间的水平速度方向，并被视为从落地点向前方 {@value #BOUNCE_LEG_BLOCKS} 格
 * 进行的第二次远程发射，前后两段使用相同的重力。</p>
 */
public class SkeletonBomb extends ThrowableProjectile implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** 爆炸溅射半径（格）。 */
    public static final double SPLASH_RADIUS = 1.5D;

    /** 炸弹第一段弹道受到的重力（格 / tick²）。 */
    public static final double THROW_GRAVITY = 0.08D;
    /** 最长存活时间（tick），超时强制引爆，避免炸弹飞出地图后永不消失。 */
    private static final int MAX_LIFE = 120;
    /** 抛出后第一段（尚未弹跳）最多飞行的格数；{@link #launch} 会按实际弧长放宽。 */
    private static final double FIRST_LEG_BLOCKS = 20.0D;
    /** 每次弹跳后固定再向前推进的格数。 */
    private static final double BOUNCE_LEG_BLOCKS = 2.5D;
    /** 每次弹跳的飞行 tick 数：10 tick ≈ 0.5 秒。 */
    private static final double BOUNCE_TICKS = 10.0D;
    /** 弹跳段行程上限在解算弧长之上额外留出的余量（格），只在没砸到地面时兜底。 */
    private static final double BOUNCE_LEG_MARGIN = 0.5D;
    /** 第一段行程上限在解算出的弹道长度之上额外留出的余量（格）。 */
    private static final double LEG_MARGIN = 2.0D;
    /** 原版抛射物在空气中每 tick 保留的速度比例（见 {@code ThrowableProjectile#tick}）。 */
    public static final double AIR_RESISTANCE = 0.99D;
    /** 炸弹使用的统一抛物线物理模型（前后两段相同）。 */
    private static final BallisticPhysics THROW_PHYSICS =
            BallisticPhysics.projectile(THROW_GRAVITY, AIR_RESISTANCE);
    /** 弹跳视为从落地点再次发射：固定向前 2.5 格、飞行 10 tick，重力与第一段相同。 */
    private static final RangedAttackProfile BOUNCE_PROFILE = RangedAttackProfile.builder(TrajectoryMode.BALLISTIC)
            .ballistic(new RangedAttackProfile.BallisticParameters(
                    THROW_PHYSICS,
                    new BallisticConstraint.FixedFlightTime(BOUNCE_TICKS),
                    0.0D,
                    1
            ))
            .build();
    /**
     * 飞行中绕自身竖直轴的自转角速度（度 / 格）。
     *
     * <p>炸弹沿弹道飞时水平方向几乎不变，原版 {@code updateRotation} 按速度方向定 yaw，
     * 于是整段飞行都是同一个朝向，看着很死。这里改成随飞行持续自转，姿态一直在变。</p>
     */
    private static final double SPIN_DEGREES_PER_BLOCK = 30.0D;
    /** 每 tick 至少自转的角度（度），保证飞得再慢也在慢慢转。 */
    private static final double MIN_SPIN_DEGREES_PER_TICK = 3.0D;
    /** 弧度转角度。 */
    private static final float RAD_TO_DEG = (float) (180.0D / Math.PI);

    private static final EntityDataAccessor<Integer> BOUNCES_LEFT =
            SynchedEntityData.defineId(SkeletonBomb.class, EntityDataSerializers.INT);

    private double damage;
    private double splashRadius = SPLASH_RADIUS;
    /** 爆炸目标可命中高度半高；由投掷者按攻击类型写入。 */
    private double targetHalfHeight = Double.POSITIVE_INFINITY;
    /** 投掷时的水平前进方向，只在炸弹几乎垂直砸下来、没有水平速度时兜底用。 */
    private Vec3 forward = Vec3.ZERO;
    /** 当前这一段（上次弹跳以来）已经飞行的距离。 */
    private double legDistance;
    private double legLimit = FIRST_LEG_BLOCKS;

    public SkeletonBomb(EntityType<? extends SkeletonBomb> entityType, Level level) {
        super(entityType, level);
    }

    public SkeletonBomb(Level level, LivingEntity owner, double damage, int bounces) {
        super(CREntities.BOMB.get(), owner, level);
        this.damage = damage;
        this.setBouncesLeft(bounces);
    }

    @Override
    protected double getDefaultGravity() {
        return THROW_GRAVITY;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("TargetHalfHeight", this.targetHalfHeight);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("TargetHalfHeight")) {
            this.targetHalfHeight = tag.getDouble("TargetHalfHeight");
        }
    }

    @Override
    protected void updateRotation() {
        if (this.level().isClientSide) {
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setXRot((float) (Mth.atan2(motion.y, horizontal) * RAD_TO_DEG));
        double step = MIN_SPIN_DEGREES_PER_TICK + horizontal * SPIN_DEGREES_PER_BLOCK;
        this.setYRot((float) Mth.wrapDegrees(this.getYRot() + step));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOUNCES_LEFT, 0);
    }

    public int getBouncesLeft() {
        return this.entityData.get(BOUNCES_LEFT);
    }

    public void setBouncesLeft(int bounces) {
        this.entityData.set(BOUNCES_LEFT, Math.max(bounces, 0));
    }

    public void setSplashRadius(double splashRadius) {
        this.splashRadius = splashRadius;
    }

    public void setTargetHalfHeight(double targetHalfHeight) {
        this.targetHalfHeight = targetHalfHeight;
    }

    public boolean isEvolved(){
        ClashUnit mob = ClashUnit.of(this.getOwner());
        if (mob != null){
            return mob.evolved();
        }
        return false;
    }

    /**
     * 应用由统一发射服务计算好的第一段弹道。
     *
     * @param velocity    初始速度（由 {@link BallisticsUtils} 反解）
     * @param aimPoint    最终瞄准点（含目标预判与地面偏移）
     * @param flightTicks 解算出的飞行 tick 数
     */
    public void launch(Vec3 velocity, Vec3 aimPoint, double flightTicks) {
        Vec3 forwardDirection = this.throwForwardDirection(aimPoint.x - this.getX(), aimPoint.z - this.getZ());
        this.applyFlight(velocity, forwardDirection, flightTicks, LEG_MARGIN);
    }

    private void applyFlight(Vec3 velocity, Vec3 forwardDirection, double flightTicks, double legMargin) {
        this.setDeltaMovement(velocity);
        this.forward = forwardDirection;
        // 出手时先对着投掷方向，之后每 tick 再叠加上自转
        this.setYRot((float) (Mth.atan2(this.forward.x, this.forward.z) * RAD_TO_DEG));
        // 第一段行程按解算出的实际弧长放宽：弧形弹道比直线长得多，
        // 沿用固定的格数上限会让炸弹在半空中就被强制引爆，落点看着又"偏后"。
        this.legDistance = 0.0D;
        this.legLimit = BallisticsUtils.estimatePathLength(velocity, flightTicks, THROW_PHYSICS) + legMargin;
    }

    /**
     * 弹跳时沿用的前进方向：优先取投掷者投掷瞬间的水平朝向。
     *
     * <p>不用"投掷点 → 预判落点"的方向，是因为贴身目标加上预判量之后，
     * 水平位移几乎全由预判量贡献，方向会被目标的移动噪声带得乱转；
     * 而投掷者此时是正对着目标的（攻击前摇里每 tick 都在看目标），朝向稳定得多。</p>
     */
    private Vec3 throwForwardDirection(double dx, double dz) {
        Entity owner = this.getOwner();
        if (owner != null) {
            Vec3 look = owner.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0D, look.z);
            if (flat.lengthSqr() > 1.0E-6D) {
                return flat.normalize();
            }
        }
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        return horizontal > 1.0E-6D ? new Vec3(dx / horizontal, 0.0D, dz / horizontal) : Vec3.ZERO;
    }

    @Override
    public void tick() {
        Vec3 before = this.position();
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        if (this.tickCount > MAX_LIFE) {
            this.explode();
            this.discard();
            return;
        }
        this.legDistance += this.position().distanceTo(before);
        if (this.legDistance >= this.legLimit) {
            this.explode();
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        this.setPos(result.getLocation());
        this.explode();
        if (this.getBouncesLeft() > 0) {
            this.setBouncesLeft(this.getBouncesLeft() - 1);
            this.bounce();
        } else {
            this.discard();
        }
    }

    /**
     * 弹跳：保留落地瞬间的水平速度方向，并从落地点向前方 {@value #BOUNCE_LEG_BLOCKS} 格
     * 进行一次新的弹道发射。飞行时间固定为 {@value #BOUNCE_TICKS} tick，重力与第一段相同。
     */
    private void bounce() {
        Vec3 direction = this.bounceDirection();
        Vec3 position = this.position();
        Vec3 aimPoint = position.add(direction.x * BOUNCE_LEG_BLOCKS, 0.0D, direction.z * BOUNCE_LEG_BLOCKS);
        RangedLaunch launch = RangedAttackService.resolve(position, aimPoint, BOUNCE_PROFILE);
        this.applyFlight(launch.velocity(), direction, launch.flightTicks(), BOUNCE_LEG_MARGIN);
    }

    /**
     * 弹跳后的前进方向：落地瞬间水平速度的方向（单位向量）。
     *
     * <p>只有炸弹几乎垂直砸下来、水平速度小到没有方向可言时，才退化到投掷方向。</p>
     */
    private Vec3 bounceDirection() {
        Vec3 motion = this.getDeltaMovement();
        Vec3 flat = new Vec3(motion.x, 0.0D, motion.z);
        if (flat.lengthSqr() > 1.0E-6D) {
            return flat.normalize();
        }
        return this.forward.lengthSqr() > 1.0E-6D ? this.forward : Vec3.ZERO;
    }

    private void explode() {
        if (this.level().isClientSide()) {
            return;
        }
        Entity owner = this.getOwner();
        DamageSource source = damageSources().explosion(this, owner);
        SplashUtils.forEachEnemyInSphere(this, this.getBoundingBox().getCenter(), this.splashRadius,
                this.targetHalfHeight, entity -> {
            // 不误伤投掷者本人和它的队友
            if (entity == owner || (owner != null && TeamUtils.isInSameTeam(owner, entity))) {
                return;
            }
            entity.hurt(source, (float) this.damage);
        });
        if (this.level() instanceof ServerLevel serverLevel) {
            double y = this.getY() + 0.25D;
            // 一个火球本体 + 少量飞散火星：觉醒炸弹会连炸三次，粒子不宜太密
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), y, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, this.getX(), y, this.getZ(), 4, 0.3D, 0.3D, 0.3D, 0.1D);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                CRSoundEvents.BOMBER_EXPLODE.get(), SoundSource.BLOCKS, 2.0F,
                (1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F) * 0.85F);
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, (state)->{
            state.setAnimation(IDLE);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
