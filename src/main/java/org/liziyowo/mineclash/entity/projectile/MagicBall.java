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
