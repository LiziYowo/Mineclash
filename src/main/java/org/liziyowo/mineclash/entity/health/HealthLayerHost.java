package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * 由 {@code LivingEntity} 的 Mixin 实现的动态生命层宿主接口。
 *
 * <p>返回顺序即伤害吸收顺序；同一实体的层实例应保持稳定。
 * 层是否存在由 ID 集合决定，当前值为 0 的层仍然存在。</p>
 */
public interface HealthLayerHost {
    List<HealthLayer> healthLayers();

    boolean hasLayer(ResourceLocation id);

    HealthLayer getLayer(ResourceLocation id);

    HealthLayer ensureLayer(ResourceLocation id, float initialAmount);

    void setLayerAmount(ResourceLocation id, float amount);

    void removeLayer(ResourceLocation id);

    float layerAmount(ResourceLocation id);

    float countedHealth();

    /** 实体加入世界后由 mixin 调用，用于执行创建条件与初始配置。 */
    void syncHealthLayersOnAdded();
}
