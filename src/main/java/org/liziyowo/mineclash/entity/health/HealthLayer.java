package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;

/**
 * 一个挂在实体上的生命层实例。层是否存在由实体持有的层集合决定，
 * 与当前值是否为 0 无关；当前值小于等于 0 表示已破损但层仍然存在。
 */
public interface HealthLayer {
    HealthLayerDefinition definition();

    default ResourceLocation id() {
        return definition().id();
    }

    float amount();

    float capacity();

    void setAmount(float amount);

    default boolean isUsable() {
        return amount() > 0.0F;
    }

    default boolean isBroken() {
        return !isUsable();
    }

    default boolean countsAsHealth() {
        return definition().countsAsHealth();
    }

    default HealthLayerDefinition.Hud hud() {
        return definition().hud();
    }

    default boolean isHudVisible() {
        return true;
    }

    default boolean canBlock(DamageSource source) {
        return isUsable() && definition().damage().canBlock().test(source);
    }

    default boolean passesExcess() {
        return definition().damage().passesExcess();
    }

    void onBlocked(DamageSource source);

    void onBroken(DamageSource source);
}
