package org.liziyowo.mineclash.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 「回血信标」共同基类：觉醒皮卡的 {@link Butterfly} 与觉醒女巫治疗骷髅阵亡生成的
 * {@link Soulmote} 共用。
 *
 * <p>出生后前 {@link #RISE_TICKS} tick 悬停/上升，随后飞向主人，接触即治疗。
 * 移动/治疗/客户端视觉都由子类通过钩子实现——蝴蝶用 GeckoLib 模型渲染，魂烬只用体积雾壳。</p>
 */
public abstract class HealingOrb extends Entity {

    private static final EntityDataAccessor<Float> HEAL_AMOUNT =
            SynchedEntityData.defineId(HealingOrb.class, EntityDataSerializers.FLOAT);

    /** 最长存活时间（30 秒），防止主人跑太远导致永远追不上。 */
    public static final int MAX_LIFE_TICKS = 600;
    /** 出生后先原地悬停/升空的时长（tick），之后才开始追人。 */
    public static final int RISE_TICKS = 15;

    @Nullable
    protected LivingEntity owner;
    protected int lifeTicks = MAX_LIFE_TICKS;
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYRot;
    private double lerpXRot;

    public HealingOrb(EntityType<? extends Entity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** 子类便利构造：设置主人、治疗量与初始位置。 */
    protected void init(LivingEntity owner, Vec3 spawnPos, float healAmount) {
        this.owner = owner;
        this.setHealAmount(healAmount);
        this.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
    }

    public float getHealAmount() {
        return this.entityData.get(HEAL_AMOUNT);
    }

    public void setHealAmount(float amount) {
        this.entityData.set(HEAL_AMOUNT, amount);
    }

    @Nullable
    public LivingEntity getOwner() {
        if (this.owner != null && !this.owner.isRemoved()) {
            return this.owner.isAlive() ? this.owner : null;
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // 放在 super.tick() 之后：baseTick 已把旧坐标存入 xOld，渲染时 xOld→x 的插值才连贯
            this.applyLerpStep();
            this.onClientTick();
            return;
        }

        LivingEntity target = this.getOwner();
        if (target == null || target.isRemoved()) {
            this.discard();
            return;
        }
        if (--this.lifeTicks <= 0) {
            this.discard();
            return;
        }
        if (this.getBoundingBox().intersects(target.getBoundingBox().inflate(-0.3D))) {
            this.deliverHeal(target);
            return;
        }

        if (this.tickCount <= RISE_TICKS) {
            this.riseTick();
            return;
        }
        this.flyTick();
    }

    protected void onClientTick() {
    }

    protected void riseTick() {
    }

    protected void flyTick(){
        LivingEntity target = this.getOwner();
        if (target == null) {
            return;
        }
        Vec3 dest = target.position().add(0.0D, target.getBbHeight() * 0.7D, 0.0D);
        Vec3 offset = dest.subtract(this.position());
        double distance = offset.length();
        Vec3 dir = offset.scale(1.0D / distance);
        double speed = flySpeed();
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        Vec3 motion = dir.scale(speed)
                .add(side.scale(Math.sin(this.tickCount * 0.35D) * 0.08D))
                .add(0.0D, Math.sin(this.tickCount * 0.5D) * 0.05D + 0.02D, 0.0D);

        this.setDeltaMovement(motion);
        this.move(MoverType.SELF, motion);
        this.setYRot((float) (Math.atan2(-motion.x, motion.z) * (180.0D / Math.PI)));
    }

    protected abstract double flySpeed();

    /** 接触主人时执行治疗，由子类实现。 */
    protected abstract void deliverHeal(LivingEntity target);

    /**
     * 收到移动包时只记下目标点，由 {@link #applyLerpStep} 逐 tick 逼近 —— 复刻 LivingEntity 的插值，
     * 避免基类 {@code Entity#lerpTo} 的硬跳。
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpXRot = xRot;
        this.lerpSteps = steps;
    }

    private void applyLerpStep() {
        if (this.lerpSteps > 0) {
            double step = 1.0D / this.lerpSteps;
            double nextX = Mth.lerp(step, this.getX(), this.lerpX);
            double nextY = Mth.lerp(step, this.getY(), this.lerpY);
            double nextZ = Mth.lerp(step, this.getZ(), this.lerpZ);
            float nextYRot = Mth.rotLerp((float) step, this.getYRot(), (float) this.lerpYRot);
            float nextXRot = (float) Mth.lerp(step, this.getXRot(), this.lerpXRot);
            this.setPos(nextX, nextY, nextZ);
            this.setYRot(nextYRot);
            this.setXRot(nextXRot);
            this.lerpSteps--;
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HEAL_AMOUNT, 0.0F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putFloat("HealAmount", this.getHealAmount());
        compound.putInt("LifeTicks", this.lifeTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        // 主人引用不持久化：若存档后再载入，信标会直接消失
        this.lifeTicks = compound.getInt("LifeTicks");
        if (compound.contains("HealAmount")) {
            this.setHealAmount(compound.getFloat("HealAmount"));
        }
    }
}
