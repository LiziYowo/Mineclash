package org.liziyowo.mineclash.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.client.renderer.VolumetricVfxRenderer;
import org.liziyowo.mineclash.entity.health.HealthLayers;

/**
 * 魂烬：觉醒女巫的“治疗骷髅”阵亡后生成的回血信标。
 *
 * <p>与 {@link Butterfly} 一样继承 {@link HealingOrb}，但自身<b>不渲染</b>，
 * 只在 {@link #onClientTick()} 里每 tick 推送一团紫色体积雾壳（无拖尾）。
 * 前 {@link HealingOrb#RISE_TICKS} tick 原地不动、雾壳缓慢放大好似逐渐出现；之后飞向觉醒女巫，
 * 接触即为其回血（并允许填充溢出生命），回完即消失。</p>
 */
public class Soulmote extends HealingOrb {

    /** 魂烬特效的整体缩放（雾壳）。 */
    private static final float SOULMOTE_SCALE = 0.75F;

    public Soulmote(EntityType<? extends Entity> entityType, Level level) {
        super(entityType, level);
    }

    public Soulmote(Level level, LivingEntity witch, Vec3 spawnPos, float healAmount) {
        this(CREntities.SOULMOTE.get(), level);
        this.init(witch, spawnPos, healAmount);
    }

    @Override
    protected void deliverHeal(LivingEntity target) {
        if (!target.isAlive()) {
            this.discard();
            return;
        }
        // 魂烬是女巫唯一允许填充溢出生命的常规治疗来源
        HealthLayers.healWithOverflow(target, this.getHealAmount());
        if (this.level() instanceof ServerLevel serverLevel) {
            // 治疗粒子用女巫紫粒（而非爱心），绕女巫身周散开并微微上飘
            serverLevel.sendParticles(ParticleTypes.WITCH,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    16, 0.4D, 0.2D, 0.4D, 0.03D);
        }
        // 回血完成：直接移除（雾壳随之消失），不再播放扩散收尾特效
        this.discard();
    }

    /**
     * 客户端每 tick 推送紫色雾壳（mode 5）：前 {@link HealingOrb#RISE_TICKS} tick 随 grow 缓慢放大（逐渐显形），
     * 之后随实体飞向女巫。无拖尾。
     */
    @Override
    protected void onClientTick() {
        float grow = Mth.clamp(this.tickCount / (float) RISE_TICKS, 0.0F, 1.0F);
        float radius = 0.10F + 0.26F * grow;
        float strength = 0.7F + 1.0F * grow;
        Vec3 pos = this.position().add(0.0D, 0.05D, 0.0D);
        VolumetricVfxRenderer.pushOrb(this.getId(),
                new VolumetricVfxRenderer.OrbVolume(pos, radius, strength, grow, SOULMOTE_SCALE, VolumetricVfxRenderer.VfxPalette.PLUM));
    }

    @Override
    protected double flySpeed() {
        return 0.5D;
    }
}
