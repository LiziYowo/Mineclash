package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * 生命层定义：身份、容量来源、伤害策略、HUD 表现与行为特质。
 */
public record HealthLayerDefinition(
        ResourceLocation id,
        int priority,
        Capacity capacity,
        Damage damage,
        Hud hud,
        boolean countsAsHealth,
        List<HealthLayerEffect> effects
) {
    public HealthLayerDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(capacity, "capacity");
        Objects.requireNonNull(damage, "damage");
        Objects.requireNonNull(hud, "hud");
        effects = List.copyOf(effects);
    }

    @FunctionalInterface
    public interface Capacity {
        float get(LivingEntity entity);
    }

    public record Damage(
            Predicate<DamageSource> canBlock,
            boolean passesExcess
    ) {
    }

    public record Hud(
            boolean rightExtension,
            boolean shieldStyle,
            boolean sharesHealthFlash
    ) {
    }
}
