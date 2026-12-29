package org.liziyowo.mineclash.card;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.network.CameraShakePayload;
import org.liziyowo.mineclash.network.ShockwavePayload;
import org.liziyowo.mineclash.network.ZapBoltPayload;
import org.liziyowo.mineclash.network.ZapImpactPayload;
import org.liziyowo.mineclash.unit.ClashUnit;
import org.liziyowo.mineclash.util.SplashUtils;

import java.util.List;
import java.util.Optional;

/**
 * 处理卡牌数据里配置的通用登场效果，用于没有实现 {@link CardSummonAware} 的生物。
 * 效果只读取 {@link LivingEntity} 的通用数据，所以不需要实体实现某个特定基类。
 */
public final class CardSummonEffects {
    private CardSummonEffects() {
    }

    public static void apply(ServerLevel level, LivingEntity source, CardSummonEffect effect) {
        if (!source.isAlive()) return;
        AttributeInstance attackDamage = source.getAttribute(Attributes.ATTACK_DAMAGE);
        double baseDamage = attackDamage != null ? attackDamage.getValue() : 0.0D;
        float damage = (float) (baseDamage * effect.damageMultiplier() + effect.flatDamage());
        switch (effect.type()) {
            case SLAM -> applySlam(level, source, effect, damage);
            case ZAP -> applyZap(level, source, effect, damage);
        }
    }

    private static void applySlam(ServerLevel level, LivingEntity source, CardSummonEffect effect, float damage) {
        SplashUtils.forEachEnemyInCylinder(source, source.getBoundingBox().getCenter(),
                effect.radius(), effect.radius(), source.getBbHeight() * 0.75D,
                target -> {
                    if (target instanceof ServerPlayer player) {
                        CameraShakePayload.sendToPlayer(player, 10.0F, 20);
                    }
                    if (target.hurt(CRDamageSources.heavyAttack(source), damage) && effect.knockback() > 0.0F) {
                        double dx = source.getX() - target.getX();
                        double dz = source.getZ() - target.getZ();
                        if (dx * dx + dz * dz > 1.0E-4D) {
                            target.knockback(effect.knockback(), dx, dz);
                        }
                    }
                });

        BlockPos ground = source.blockPosition().below();
        BlockState blockState = level.getBlockState(ground);
        if (!blockState.isAir()) {
            for (int i = 0; i < 150; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double radius = level.random.nextDouble() * effect.radius();
                double x = source.getX() + Math.cos(angle) * radius;
                double z = source.getZ() + Math.sin(angle) * radius;
                level.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                        x, source.getY(), z, 1, 0.1D, 0.1D, 0.1D, 0.1D);
            }
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(source,
                new ShockwavePayload(
                        (float) source.getX(),
                        (float) source.getY(),
                        (float) source.getZ(),
                        effect.radius(),
                        24));
        playSound(level, source, effect);
    }

    private static void applyZap(ServerLevel level, LivingEntity source, CardSummonEffect effect, float damage) {
        List<LivingEntity> targets = SplashUtils.findEnemiesInCylinder(source,
                source.getBoundingBox().getCenter(), effect.radius(), effect.radius(),
                source.getBbHeight() * 0.75D);
        for (LivingEntity target : targets) {
            if (target.hurt(CRDamageSources.mobElectric(source), damage) && effect.stunTicks() > 0) {
                target.addEffect(new MobEffectInstance(CREffects.STUN, effect.stunTicks()));
            }
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(source,
                    new ZapBoltPayload(source.getId(), target.getId(), 10, 0.075F));
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(source,
                    new ZapImpactPayload(source.getId(), target.getId(), 0.15F, 6));
        }
        playSound(level, source, effect);
    }

    private static void playSound(ServerLevel level, LivingEntity source, CardSummonEffect effect) {
        Optional<ResourceLocation> soundId = effect.sound();
        ClashUnit unit = ClashUnit.of(source);
        if (unit != null && unit.evolved() && effect.evolvedSound().isPresent()) {
            soundId = effect.evolvedSound();
        }
        if (soundId.isEmpty()) return;
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(soundId.get()).orElse(null);
        if (sound == null) return;
        level.playSound(null, source.getX(), source.getY(), source.getZ(), sound, source.getSoundSource(),
                1.0F, 1.0F);
    }
}
