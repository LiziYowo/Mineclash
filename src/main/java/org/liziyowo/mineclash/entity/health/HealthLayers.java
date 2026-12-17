package org.liziyowo.mineclash.entity.health;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import java.util.List;

public final class HealthLayers {
    private HealthLayers() {
    }

    /** 真护盾的默认格挡判定：无视护盾的伤害不经过护盾。 */
    public static boolean defaultCanBlock(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_SHIELD);
    }

    public static List<HealthLayer> layers(Entity entity) {
        return entity instanceof HealthLayerHost host ? host.healthLayers() : List.of();
    }

    public static HealthLayer activeLayer(Entity entity, HealthLayerType type) {
        for (HealthLayer layer : layers(entity)) {
            if (layer.type() == type && layer.isActive()) {
                return layer;
            }
        }
        return null;
    }
}
