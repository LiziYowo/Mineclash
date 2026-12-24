package org.liziyowo.mineclash.entity.projectile;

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
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.entity.mob.ClashWitch;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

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
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!result.getEntity().isAlliedTo(this)){
            this.explode();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        this.explode();
    }

    private void explode(){
        SplashUtils.forEachEnemyInSphere(this, this.getBoundingBox().getCenter(), getSplashRadius(),
                entity -> entity.hurt(damageSources().indirectMagic(this, this.getOwner()), damage));
        this.playSound(CRSoundEvents.WITCH_MAGIC_HIT.get(),1.0f,0.8f+random.nextFloat()*0.4f);
        if (!this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, (byte)3);
            this.discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        super.handleEntityEvent(id);
        if (id == 3 && this.level().isClientSide()) {
            // 爆炸特效与球壳/尾迹同倍缩放：觉醒 1.25、普通 1.0
            float scale = this.ownerEvolved() ? 1.25F : 1.0F;
            VolumetricVfxRenderer.spawnExplosion(this.getBoundingBox().getCenter(), this.getSplashRadius(), VolumetricVfxRenderer.VfxPalette.evolved(ownerEvolved()), scale);
        }
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && !this.isRemoved()) {
            this.checkExpandedCollision();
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
     * 原版 {@link ProjectileUtil#getHitResultOnMoveVector} 使用固定的 0.3 格目标包围盒膨胀，
     * 且只把弹体包围盒用于粗筛，所以单纯放大 {@code MAGIC_BALL} 的尺寸并不会扩大实际命中范围。
     * 这里按弹体宽度额外增加命中容差，并用同样的射线检测补一次，避免高速/擦边时从目标旁边穿过去。
     */
    private void checkExpandedCollision() {
        Vec3 start = this.position();
        Vec3 movement = this.getDeltaMovement();
        Vec3 end = start.add(movement);
        if (movement.lengthSqr() < 1.0E-8D) {
            return;
        }
        HitResult blockHit = this.level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        float margin = 0.3F + this.getBbWidth() * 0.5F;
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                this.level(), this, start, end,
                this.getBoundingBox().expandTowards(movement).inflate(1.0D),
                this::canHitEntity, margin);
        if (entityHit != null) {
            this.hitTargetOrDeflectSelf(entityHit);
        }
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
