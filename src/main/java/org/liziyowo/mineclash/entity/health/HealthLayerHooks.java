package org.liziyowo.mineclash.entity.health;

import net.minecraft.world.damagesource.DamageSource;

/**
 * 由具体实体实现的通用生命层行为钩子。未覆盖的方法使用通用默认行为。
 */
public interface HealthLayerHooks {
    /** 是否允许该实体持有护盾层（例如骷髅将军仅在觉醒时持有）。 */
    default boolean shouldHaveShield() {
        return true;
    }

    default void onShieldBlock(DamageSource source) {
    }

    default void onShieldBreak(DamageSource source) {
    }

    /** 标准治疗和显式溢出治疗都会触发。 */
    default void onHealed(float amount) {
    }
}
