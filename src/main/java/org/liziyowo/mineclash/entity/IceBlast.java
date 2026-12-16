package org.liziyowo.mineclash.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.*;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.util.SplashUtils;

import java.util.List;

/**
 * 觉醒冰雪精灵留下的「寒霜回响」：贴在刚被冰到的目标身上，倒计时结束后再补一发
 * 完全相同的伤害 + 冰冻（{@link #FREEZE_TICKS}）。
 * <p>
 * 为什么需要一个实体而不是直接延时：冰雪精灵在 {@code explode()} 里当场 {@code discard()}，
 * 自己没机会计时；而且第二次伤害需要一个<b>仍然存活的攻击者</b>作为伤害来源，
 * {@code LivingIncomingDamage} 是按 causer 取 {@link CRLeveled} 倍率的，
 * 所以这里把释放者的等级复制过来（和召唤物继承等级一样的思路），保证两次伤害强度一致。
 * <p>
 * 本体不渲染（注册到 {@code NoopRenderer}）、无碰撞无重力、不可被攻击，
 * 视觉表现全靠服务端撒雪花粒子。
 */
public class IceBlast extends Entity implements CRLeveled {

    /** 默认延时：3 秒。 */
    public static final int DEFAULT_DELAY = 60;
    /** 冰冻时长：1.1 秒（22 tick）。 */
    public static final int FREEZE_TICKS = 22;

    @Nullable
    private LivingEntity target;
    private float damage;
    private int delayTicks = DEFAULT_DELAY;
    private int level = CRLeveled.MIN_LEVEL;

    public IceBlast(EntityType<? extends IceBlast> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public IceBlast(Level level, LivingEntity owner, LivingEntity target, float damage, int delayTicks) {
        this(CREntities.ICE_BLAST.get(), level);
        this.target = target;
        this.damage = damage;
        this.delayTicks = Math.max(0, delayTicks);
        this.level = CRLeveled.of(owner);
        this.moveTo(target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }

        LivingEntity current = this.getTarget();
        if (current == null) {
            this.discard();
            return;
        }

        this.setPos(current.getX(), current.getY() + current.getBbHeight() * 0.5D, current.getZ());

        if (--this.delayTicks > 0) {
            if (this.tickCount % 8 == 0 && this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                        current.getX(), current.getY() + current.getBbHeight() * 0.5D, current.getZ(),
                        3, 0.3D, 0.35D, 0.3D, 0.02D);
            }
            return;
        }
        this.explode();
    }

    /** 二次爆发：同样的 mob_freeze 伤害 + 同样的冰冻时长。 */
    private void explode() {
        ServerLevel level = (ServerLevel) this.level();
        this.playSound(CRSoundEvents.ICE_SPIRIT_EXPLODE.get(), 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.SNOWFLAKE,this.getX(),this.getY(),this.getZ(),50,0.5d,0.5d,0.5d,0.2f);
        LivingEntity target = this.target;
        SplashUtils.forEachInSphere(level, target.getBoundingBox().getCenter(), 2.0D,
                entity -> !entity.isAlliedTo(this),
                entity -> {
                    if (entity.hurt(CRDamageSources.mobFreeze(this), this.damage)) {
                        entity.addEffect(new MobEffectInstance(CREffects.FREEZE, IceBlast.FREEZE_TICKS));
                    }
                });
        this.discard();
    }

    @Nullable
    private LivingEntity getTarget() {
        if (this.target != null && !this.target.isRemoved() && this.target.isAlive()) {
            return this.target;
        }
        this.target = null;
        return null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public int crLevel() {
        return this.level;
    }

    @Override
    public void setCrLevel(int level) {
        this.level = level;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putFloat("FrostDamage", this.damage);
        compound.putInt("FrostDelay", this.delayTicks);
        compound.putInt("Level", this.level);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        // 目标引用不持久化：重载后找不到主人，下一次 tick 会直接消失
        if (compound.contains("FrostDamage")) {
            this.damage = compound.getFloat("FrostDamage");
        }
        if (compound.contains("FrostDelay")) {
            this.delayTicks = compound.getInt("FrostDelay");
        }
        if (compound.contains("Level")) {
            this.level = compound.getInt("Level");
        }
    }
}
