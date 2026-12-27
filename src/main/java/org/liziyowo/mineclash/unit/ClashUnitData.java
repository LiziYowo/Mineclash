package org.liziyowo.mineclash.unit;

import net.minecraft.world.entity.Entity;

/**
 * 任意实现 {@link ClashUnit} 的实体共享的兵种状态。
 *
 * <p>由 {@code LivingEntity} 的 Mixin 提供；第三方实体的数值、觉醒、英雄和强化状态
 * 不再需要自己定义同步字段。</p>
 */
public interface ClashUnitData {
    boolean evolvedFlag();

    void setEvolvedFlag(boolean value);

    boolean heroicFlag();

    void setHeroicFlag(boolean value);

    boolean boostedFlag();

    void setBoostedFlag(boolean value);

    int appliedDefinitionVersion();

    void setAppliedDefinitionVersion(int version);

    static ClashUnitData of(Entity entity) {
        if (entity instanceof ClashUnitData data) {
            return data;
        }
        throw new IllegalStateException("Entity is not a ClashUnit data host: " + entity);
    }
}
