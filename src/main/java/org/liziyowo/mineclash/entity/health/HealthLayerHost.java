package org.liziyowo.mineclash.entity.health;

import java.util.List;

/**
 * 持有可吸收伤害生命层的实体。
 */
public interface HealthLayerHost {
    /** 返回顺序即伤害吸收顺序；同一实体的层实例应保持稳定。 */
    List<HealthLayer> healthLayers();
}
