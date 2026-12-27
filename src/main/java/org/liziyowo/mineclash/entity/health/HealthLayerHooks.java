package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;

/**
 * 由实体实现的“层的生命周期策略”钩子。创建条件与判断仍由实体逻辑决定。
 */
public interface HealthLayerHooks {
    /** 该实体当前是否应该持有护盾层（例如骷髅将军仅觉醒时持有）。 */
    default boolean shouldHaveShield() {
        return true;
    }

    /** 该实体护盾层的 ID。 */
    default ResourceLocation shieldLayerId() {
        return HealthLayerDefinitions.GENERIC_SHIELD;
    }

    /** 该实体过量生命层的 ID。 */
    default ResourceLocation excessLayerId() {
        return HealthLayerDefinitions.GENERIC_EXCESS;
    }

    /** 标准治疗和显式过量治疗都会触发。 */
    default void onHealed(float amount) {
    }
}
