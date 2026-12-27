package org.liziyowo.mineclash.entity.projectile;

import org.liziyowo.mineclash.util.TeamUtils;
import org.liziyowo.mineclash.util.SplashUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.entity.mob.ClashWitch;
import org.liziyowo.mineclash.network.MagicBallExplosionPayload;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;

public class MagicBall extends AbstractHurtingProjectile implements GeoEntity {

    private float damage = 1.0f;

    private static final EntityDataAccessor<Float> SPLASH_RADIUS =
            SynchedEntityData.defineId(MagicBall.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MagicBall(EntityType<? extends MagicBall> entityType, Level level) {
        super(entityType, level);
    }

    public MagicBall(LivingEntity owner, Vec3 movement, Level level){
        super(CREntities.MAGIC_BALL.get(),owner,movement, level);
    }

    /**
     * 估算魔法球飞行指定距离所需的 tick 数。
     *
     * <p>魔法球继承自 {@link AbstractHurtingProjectile}：初始速度为
     * {@code accelerationPower}=0.1，之后每 tick 按 {@code (v + 0.1) * 0.95} 加速。
     * 预判目标移动时需要这个实际飞行时间，而不是按某个固定“速度”估算。</p>
     */
    public static double estimateFlightTicks(double distance) {
        if (distance <= 0.0D) {
            return 0.0D;
        }
        double speed = 0.1D;
        double travelled = 0.0D;
        double ticks = 0.0D;
        while (travelled < distance && ticks < 200.0D) {
            travelled += speed;
            speed = (speed + 0.1D) * 0.95D;
            ticks += 1.0D;
        }
        return ticks;
    }

    @Override
    protected boolean canHitEntity(Entity candidate) {
        // 跳过友方碰撞，让法球能越过自己刚召出来的前排。
        return super.canHitEntity(candidate)
                && !TeamUtils.isInSameTeam(this, candidate);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!TeamUtils.isInSameTeam(this, result.getEntity())) {
            this.explode(result.getLocation());
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        this.explode(result.getLocation());
    }

    private void explode(Vec3 center){
        if (this.level().isClientSide()) {
            return;
        }
        SplashUtils.forEachEnemyInSphere(this, center, getSplashRadius(),
                entity -> entity.hurt(CRDamageSources.spellMagic(this, this.getOwner()), damage));
        this.playSound(CRSoundEvents.WITCH_MAGIC_HIT.get(),1.0f,0.8f+random.nextFloat()*0.4f);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(this,
                new MagicBallExplosionPayload((float) center.x, (float) center.y, (float) center.z,
                        this.getSplashRadius(), this.ownerEvolved()));
        this.discard();
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && !this.isRemoved()) {
            EntityHitResult entityHit = this.findExpandedEntityHit();
            if (entityHit != null) {
                // 把弹体挪到真正的命中点再处理命中。否则高速飞行时爆炸位置还是本 tick 的起点，
                // 会落在目标前方接近一个 tick 位移的距离上，溅射范围可能够不到目标。
                this.setPos(entityHit.getLocation());
                this.hitTargetOrDeflectSelf(entityHit);
                return;
            }
        }
        if (this.isRemoved()) {
            return;
        }
        super.tick();
        // 体积特效：每 tick 推送飞行彗尾（仅客户端）。渲染器负责位置插值与尾迹累积。
        // 注意 position() 是实体脚底，特效要取包围盒中心（抬高半个身高），否则雾球会挂在实体下半部。
        if (this.level().isClientSide()) {
            Vec3 dir = this.getDeltaMovement();
            if (dir.lengthSqr() < 1.0E-6D) {
                dir = new Vec3(0.0D, 0.0D, 1.0D);
            }
            Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
            // 觉醒女巫的魔法球特效整体放大 1.25 倍（球壳/尾迹/爆炸），普通女巫不变
            float scale = this.ownerEvolved() ? 1.25F : 1.0F;
            VolumetricVfxRenderer.pushFlight(this.getId(),
                    new VolumetricVfxRenderer.FlightVolume(center, dir, 0.34F, scale, VolumetricVfxRenderer.VfxPalette.evolved(this.ownerEvolved())));
        }
    }

    /**
     * 原版命中检测使用固定的 0.3 格目标包围盒膨胀，且只把弹体包围盒用于粗筛，
     * 单纯放大 {@code MAGIC_BALL} 的尺寸并不会扩大实际命中范围。
     * 另外，原版带自定义膨胀参数的重载射线检测没有处理“射线起点已经在目标包围盒内”的情况
     * （{@code AABB#clip} 在起点位于盒内时返回空），贴身攻击时魔法球正好会从目标身体里生成，
     * 于是直接穿过去。这里按弹体宽度增加命中容差，并补上起点已在包围盒内的判定。
     */
    private @Nullable EntityHitResult findExpandedEntityHit() {
        Vec3 start = this.position();
        Vec3 movement = this.getDeltaMovement();
        Vec3 end = start.add(movement);
        HitResult blockHit = this.level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        float margin = 0.3F + this.getBbWidth() * 0.5F;
        return this.findEntityHit(start, end,
                this.getBoundingBox().expandTowards(movement).inflate(1.0D), margin);
    }

    private @Nullable EntityHitResult findEntityHit(Vec3 start, Vec3 end, AABB searchBox, float margin) {
        Entity nearest = null;
        Vec3 nearestLocation = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Entity candidate : this.level().getEntities(this, searchBox,
                entity -> this.canHitEntity(entity) && !entity.isAlliedTo(this))) {
            AABB bodyBox = candidate.getBoundingBox();
            AABB toleranceBox = bodyBox.inflate(margin);
            Vec3 location = null;
            if (bodyBox.contains(start)) {
                // 贴身时弹体直接从目标身体里生成，射线起点在包围盒内，AABB#clip 会返回空。
                location = start;
            } else {
                Optional<Vec3> bodyHit = bodyBox.clip(start, end);
                if (bodyHit.isPresent()) {
                    // 真正穿过目标身体时，以身体表面的接触点作为爆炸点，
                    // 不要用外扩容差盒的边界，否则会看起来在目标前方提前爆炸。
                    location = bodyHit.get();
                } else if (toleranceBox.contains(start)) {
                    location = nearestPoint(bodyBox, start);
                } else {
                    Optional<Vec3> toleranceHit = toleranceBox.clip(start, end);
                    if (toleranceHit.isPresent()) {
                        location = toleranceHit.get();
                    }
                }
            }
            if (location != null) {
                double distance = start.distanceToSqr(location);
                if (distance < nearestDistance) {
                    nearest = candidate;
                    nearestLocation = location;
                    nearestDistance = distance;
                }
            }
        }
        return nearest == null ? null : new EntityHitResult(nearest, nearestLocation);
    }

    private static Vec3 nearestPoint(AABB box, Vec3 point) {
        return new Vec3(
                Math.max(box.minX, Math.min(point.x, box.maxX)),
                Math.max(box.minY, Math.min(point.y, box.maxY)),
                Math.max(box.minZ, Math.min(point.z, box.maxZ)));
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public void setSplashRadius(float splashRadius) {
        this.entityData.set(SPLASH_RADIUS, splashRadius);
    }

    public float getSplashRadius() {
        return this.entityData.get(SPLASH_RADIUS);
    }

    private boolean ownerEvolved() {
        return this.getOwner() instanceof ClashWitch witch && witch.evolved();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPLASH_RADIUS, 1.0F);
    }

    @Override
    public @Nullable PlayerTeam getTeam() {
        return this.getOwner() == null ? super.getTeam() : getOwner().getTeam();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
