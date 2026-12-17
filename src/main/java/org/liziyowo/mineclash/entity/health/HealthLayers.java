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

    /** 先按受击者等级减伤，再依次扣除各层，返回本体承受的伤害。 */
    public static float absorb(List<HealthLayer> layers, DamageSource source, float incoming, double targetMultiplier) {
        // 护盾、溢出生命和本体必须使用同一种单位。外部已缩放的实体传入 1。
        float damage = (float) (incoming / targetMultiplier);
        for (HealthLayer layer : layers) {
            if (damage <= 0) break;
            if (!layer.isActive() || !layer.canBlock(source)) continue;
            float available = layer.amount();
            if (available <= 0) continue;
            if (damage < available) {
                layer.setAmount(available - damage);
                layer.onBlock(source);
                return 0;
            }
            layer.setAmount(0);
            layer.onBreak(source);
            if (!layer.passesExcess()) return 0;
            damage -= available;
        }
        return damage;
    }
}
