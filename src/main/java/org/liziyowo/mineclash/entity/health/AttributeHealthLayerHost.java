package org.liziyowo.mineclash.entity.health;

/**
 * 由 {@code LivingEntity} 的 Mixin 实现的通用生命层状态访问接口。
 *
 * <p>护盾上限来自 {@code mineclash:shield_health}，溢出生命上限为
 * {@code 最大生命值 * mineclash:overflow_health_ratio}；当前值同步并持久化在实体上。</p>
 */
public interface AttributeHealthLayerHost {
    float getShieldAmount();

    void setShieldAmount(float amount);

    float getShieldCapacity();

    float getOverflowAmount();

    void setOverflowAmount(float amount);

    float getOverflowCapacity();
}
