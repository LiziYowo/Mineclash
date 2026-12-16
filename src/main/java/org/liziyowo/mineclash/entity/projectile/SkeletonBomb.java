package org.liziyowo.mineclash.entity.projectile;

import org.liziyowo.mineclash.util.TargetUtils;
import org.liziyowo.mineclash.util.TeamUtils;
import net.minecraft.core.particles.ParticleTypes;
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
import org.liziyowo.mineclash.entity.mob.ClashMob;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * 炸弹人抛出的炸弹。
 *
 * <p>炸弹按抛物线飞行，砸到地面（方块）时引爆，对范围内生物造成溅射伤害。
 * 觉醒炸弹人抛出的炸弹还会在方块上弹跳，每次弹跳都会再次引爆：
 * 弹跳保留落地瞬间的水平速度方向，重设速度大小，使下次落点固定在前方
 * {@value #BOUNCE_LEG_BLOCKS} 格、拱高固定为 {@value #BOUNCE_APEX_HEIGHT} 格。</p>
 */
public class SkeletonBomb extends ThrowableProjectile implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** 爆炸溅射半径（格）。 */
    public static final double SPLASH_RADIUS = 1.5D;

    /** 炸弹受到的重力（格 / tick²）。 */
    private static final double GRAVITY = 0.08D;
    /** 最长存活时间（tick），超时强制引爆，避免炸弹飞出地图后永不消失。 */
    private static final int MAX_LIFE = 120;
    /** 抛出后第一段（尚未弹跳）最多飞行的格数；{@link #throwAt} 会按实际弧长放宽。 */
    private static final double FIRST_LEG_BLOCKS = 20.0D;
    /** 每次弹跳后固定再向前推进的格数。 */
    private static final double BOUNCE_LEG_BLOCKS = 2.5D;
    /** 每次弹跳的飞行 tick 数：10 tick ≈ 0.5 秒。 */
    private static final double BOUNCE_TICKS = 10.0D;
    /** 每次弹跳弹起的高度（格）：拱高与飞行时间一起定出弹跳段的重力。 */
    private static final double BOUNCE_APEX_HEIGHT = 0.4D;
    /**
     * 弹跳段的重力，由上面的拱高反解：h = g·T²/8 得 g = 8h / T²。
     * 只有把弹跳段的重力调小，才能在把间隔拉长到 0.5 秒的同时让弹跳高度比原来更低。
     */
    private static final double BOUNCE_GRAVITY = 8.0D * BOUNCE_APEX_HEIGHT / (BOUNCE_TICKS * BOUNCE_TICKS);
    /** 弹跳段行程上限在解算弧长之上额外留出的余量（格），只在没砸到地面时兜底。 */
    private static final double BOUNCE_LEG_MARGIN = 0.5D;
    /** 抛物线飞行：期望水平速度上限（格 / tick，指实际平均值）与飞行 tick 数上下限。 */
    private static final double THROW_HORIZONTAL_SPEED = 0.62D;
    private static final double MIN_THROW_TICKS = 10.0D;
    private static final double MAX_THROW_TICKS = 30.0D;
    /**
     * 期望弹道拱高：最高点至少比起点与落点的连线高 {@link #ARC_MIN_HEIGHT} 格，
     * 且不低于水平距离的 {@link #ARC_HEIGHT_RATIO} 倍。拱高定下来，飞行时间也就定下来了。
     */
    private static final double ARC_HEIGHT_RATIO = 0.22D;
    private static final double ARC_MIN_HEIGHT = 0.9D;
    /** 第一段行程上限在解算出的弹道长度之上额外留出的余量（格）。 */
    private static final double LEG_MARGIN = 2.0D;
    /** 原版抛射物在空气中每 tick 保留的速度比例（见 {@code ThrowableProjectile#tick}）。 */
    private static final double AIR_RESISTANCE = 0.99D;
    /** 每 tick 损失的动能比例，即 1 - {@link #AIR_RESISTANCE}。 */
    private static final double DRAG = 1.0D - AIR_RESISTANCE;
    /** 预判时允许的目标每 tick 位移上限（格），避免传送、鞘翼等异常速度导致瞄得过远。 */
    private static final double MAX_LEAD_SPEED = 0.5D;
    /** 预判迭代次数：飞行时间取决于预判点，预判点又取决于飞行时间。 */
    private static final int PREDICTION_ITERATIONS = 4;
    /** 瞄准高度在目标身上的比例：0 = 脚底，1 = 头顶。炸弹落地才炸，所以瞄地面。 */
    private static final double AIM_HEIGHT_SCALE = 0.0D;
    /** 瞄准点再往下压一点点，保证炸弹真的砸到地面，而不是贴着地面飞过去。 */
    private static final double AIM_GROUND_DEPTH = 0.1D;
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
    /** 投掷时的水平前进方向，只在炸弹几乎垂直砸下来、没有水平速度时兜底用。 */
    private Vec3 forward = Vec3.ZERO;
    /** 是否已经进入弹跳段，决定 {@link #getDefaultGravity()} 用哪档重力。 */
    private boolean bouncing;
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
        // 弹跳段用更低的重力：飞行时间拉长到 0.5 秒，弹起的高度还能比原来更低
        return this.bouncing ? BOUNCE_GRAVITY : GRAVITY;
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

    public boolean isEvolved(){
        if (this.getOwner() instanceof ClashMob mob){
            return mob.evolved();
        }
        return false;
    }

    /**
     * 按抛物线把炸弹抛向目标。
     *
     * <p>炸弹落地才引爆，所以瞄准点取目标脚下的地面：抛物线在预判时刻正好降到地面，
     * 落点就是目标届时所在的位置。</p>
     *
     * <p>水平上按目标每 tick 的真实位移 {@code targetMotion} 提前量推算落点，
     * 再由落点距离定出飞行 tick 数，最后反解初速度，解算全程计入每 tick 的空气阻力。</p>
     *
     * @param targetMotion 目标每 tick 的水平位移（格）
     */
    public void throwAt(LivingEntity target, Vec3 targetMotion) {
        Vec3 lead = this.limitLead(targetMotion);
        double ticks = this.estimateFlightTicks(target, lead);
        double dx = target.getX() + lead.x * ticks - this.getX();
        double dz = target.getZ() + lead.z * ticks - this.getZ();
        double dy = target.getY(AIM_HEIGHT_SCALE) - AIM_GROUND_DEPTH - this.getY();
        double sum = this.dragSum(ticks);
        // 水平：dx = vx * sum                        -> vx = dx / sum
        // 垂直：dy = vy * sum - (g / DRAG) * (ticks - sum) -> 反解出 vy
        double vy = (dy + (GRAVITY / DRAG) * (ticks - sum)) / sum;
        Vec3 velocity = new Vec3(dx / sum, vy, dz / sum);
        this.setDeltaMovement(velocity);
        this.forward = this.throwForwardDirection(dx, dz);
        // 出手时先对着投掷方向，之后每 tick 再叠加上自转
        this.setYRot((float) (Mth.atan2(this.forward.x, this.forward.z) * RAD_TO_DEG));
        // 第一段行程按解算出的实际弧长放宽：弧形弹道比直线长得多，
        // 沿用固定的格数上限会让炸弹在半空中就被强制引爆，落点看着又"偏后"。
        this.legDistance = 0.0D;
        this.legLimit = this.estimatePathLength(velocity, ticks, GRAVITY) + LEG_MARGIN;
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

    /** 迭代求出飞行 tick 数：飞行时间决定预判点，预判点又决定飞行时间。 */
    private double estimateFlightTicks(LivingEntity target, Vec3 lead) {
        double ticks = MIN_THROW_TICKS;
        for (int i = 0; i < PREDICTION_ITERATIONS; i++) {
            double dx = target.getX() + lead.x * ticks - this.getX();
            double dz = target.getZ() + lead.z * ticks - this.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            // 取"按期望速度"与"按期望拱高"里更久的那个：远距离受速度约束，
            // 近距离受拱高约束，于是近距离也不会因为飞得太快而被拉成一条直线。
            double bySpeed = horizontal / THROW_HORIZONTAL_SPEED;
            double byArc = this.arcFlightTicks(horizontal);
            ticks = Mth.clamp(Math.max(bySpeed, byArc), MIN_THROW_TICKS, MAX_THROW_TICKS);
        }
        return ticks;
    }

    /**
     * 由期望拱高反推飞行 tick 数。
     *
     * <p>抛体飞行 T 个 tick 后，最高点比"起点—落点"连线高约 g·T²/8，
     * 于是 T = sqrt(8h / g)。飞得越久弧越弯，所以把拱高定下来，
     * 弹道形状也就定下来了，剩下的交给 {@link #throwAt} 去反解初速度。</p>
     */
    private static double arcFlightTicks(double horizontal) {
        double height = ARC_MIN_HEIGHT + horizontal * ARC_HEIGHT_RATIO;
        return Math.sqrt(8.0D * height / GRAVITY);
    }

    /** 按解算出的初速度模拟一遍弹道，得出路径长度（格），用来放宽这一段行程的上限。 */
    private static double estimatePathLength(Vec3 velocity, double ticks, double gravity) {
        double x = velocity.x;
        double y = velocity.y;
        double z = velocity.z;
        double length = 0.0D;
        for (int i = 0; i < Mth.ceil(ticks); i++) {
            length += Math.sqrt(x * x + y * y + z * z);
            x *= AIR_RESISTANCE;
            y = y * AIR_RESISTANCE - gravity;
            z *= AIR_RESISTANCE;
        }
        return length;
    }

    /** 前 n 个 tick 的速度衰减系数之和，即 sum(AIR_RESISTANCE^k)，k = 0..n-1。 */
    private static double dragSum(double ticks) {
        return (1.0D - Math.pow(AIR_RESISTANCE, ticks)) / DRAG;
    }

    /** 把目标每 tick 的位移限制在 {@link #MAX_LEAD_SPEED} 以内。 */
    private static Vec3 limitLead(Vec3 motion) {
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        if (horizontal < 1.0E-6D) {
            return Vec3.ZERO;
        }
        double scale = Math.min(1.0D, MAX_LEAD_SPEED / horizontal);
        return new Vec3(motion.x * scale, 0.0D, motion.z * scale);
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
     * 弹跳：保留落地瞬间的水平速度方向，重设速度大小。
     *
     * <p>方向只取落地那一刻水平速度的单位向量，不引入命中面、投掷者朝向等其它因素，
     * 于是弹跳前后轨迹是连续的，不会突然拐弯。大小则完全由"下一次落地点"决定：</p>
     * <ul>
     *     <li>水平：固定推进 {@value #BOUNCE_LEG_BLOCKS} 格 → {@code speed = 距离 / dragSum(T)}；</li>
     *     <li>垂直：落点与弹跳点等高（dy = 0），按弹跳段重力 {@link #BOUNCE_GRAVITY} 反解
     *     {@code vy}，拱高即 {@value #BOUNCE_APEX_HEIGHT} 格。</li>
     * </ul>
     * <p>飞行 {@value #BOUNCE_TICKS} 个 tick（≈0.5 秒）后炸弹正好落回地面，落点因此是固定的。</p>
     */
    private void bounce() {
        Vec3 direction = this.bounceDirection();
        double sum = this.dragSum(BOUNCE_TICKS);
        double speed = BOUNCE_LEG_BLOCKS / sum;
        double vy = (BOUNCE_GRAVITY / DRAG) * (BOUNCE_TICKS - sum) / sum;
        Vec3 velocity = new Vec3(direction.x * speed, vy, direction.z * speed);
        this.setDeltaMovement(velocity);
        this.bouncing = true;
        this.legDistance = 0.0D;
        this.legLimit = this.estimatePathLength(velocity, BOUNCE_TICKS, BOUNCE_GRAVITY) + BOUNCE_LEG_MARGIN;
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
        List<LivingEntity> entities = TargetUtils.getNearbyEntities(this, false, this.splashRadius);
        for (LivingEntity entity : entities) {
            // 不误伤投掷者本人和它的队友
            if (entity == owner || (owner != null && TeamUtils.isInSameTeam(owner, entity))) {
                continue;
            }
            entity.hurt(source, (float) this.damage);
        }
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

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, (state)->{
            state.setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
