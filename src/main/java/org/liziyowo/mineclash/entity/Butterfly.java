package org.liziyowo.mineclash.entity;

import net.minecraft.core.particles.DustColorTransitionOptions;
import org.joml.Vector3f;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.mob.Pekka;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 觉醒皮卡超人击杀敌人后掉落的治愈蝴蝶。
 * 蝴蝶在敌人阵亡的位置生成，随后振翅飞回主人身边，抵达后为其治疗。
 *
 * <p>与觉醒女巫治疗骷髅的 {@link Soulmote} 共用 {@link HealingOrb} 基类；
 * 区别是蝴蝶用 GeckoLib 模型渲染并上升起飞，魂烬只用体积雾壳且原地显形。</p>
 */
public class Butterfly extends HealingOrb implements GeoEntity {

    /** 升空速度（格/tick）—— 15 tick 共升起约 0.75 格，够看清又不拖沓。 */
    private static final double RISE_SPEED = 0.08D;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Butterfly(EntityType<? extends Entity> entityType, Level level) {
        super(entityType, level);
    }

    public Butterfly(Level level, LivingEntity owner, Vec3 spawnPos, float healAmount) {
        this(CREntities.BUTTERFLY.get(), level);
        this.init(owner, spawnPos, healAmount);
    }

    private static final DustColorTransitionOptions HEAL_MOTE = new DustColorTransitionOptions(
            new Vector3f(.54f, 1, .94f), new Vector3f(.57f, .28f, 1), .82f);

    @Override
    protected void onClientTick() {
        if (this.tickCount % 3 == 0) {
            this.level().addParticle(HEAL_MOTE,
                    this.getRandomX(0.3D), this.getRandomY(), this.getRandomZ(0.3D),
                    0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    protected void riseTick() {
        double sway = Math.sin(this.tickCount * 0.35D) * 0.02D;
        Vec3 motion = new Vec3(sway, RISE_SPEED, Math.cos(this.tickCount * 0.35D) * 0.02D);
        this.setDeltaMovement(motion);
        this.move(MoverType.SELF, motion);
        this.setYRot(this.getYRot() + 180.0F / HealingOrb.RISE_TICKS);
    }

    @Override
    protected double flySpeed() {
        double distance = this.getOwner().position().add(0.0D, this.getOwner().getBbHeight() * 0.7D, 0.0D).subtract(this.position()).length();
        return Mth.clamp(distance * 0.08D, 0.15D, 0.6D);
    }

    @Override
    protected void deliverHeal(LivingEntity entity) {
        if (!entity.isAlive()) {
            this.discard();
            return;
        }
        float amount = this.getHealAmount();
        if (entity instanceof Pekka pekka) {
            float postHealth = pekka.getHealth() + amount;
            if (postHealth > pekka.getMaxHealth()) {
                pekka.setShieldHealth(postHealth - pekka.getMaxHealth());
            }
            pekka.triggerBladeGlow();
        }
        entity.heal(amount);
        this.playSound(CRSoundEvents.EVOLVED_PEKKA_HEAL.get(), 1.0F, 1.0F);
        if (this.level() instanceof ServerLevel serverLevel) {
            // 蝴蝶在护甲附近收束，给头顶的回血闪光和剩余生命留出空间。
            serverLevel.sendParticles(HEAL_MOTE, entity.getX(), entity.getY(.65), entity.getZ(),
                    8, .36, .17, .36, .035);
        }
        this.discard();
    }

    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", state -> {
            state.setAnimation(FLY);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
