package org.liziyowo.mineclash.entity.health;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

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

    public static HealthLayer layer(Entity entity, HealthLayerType type) {
        for (HealthLayer layer : layers(entity)) {
            if (layer.type() == type) {
                return layer;
            }
        }
        return null;
    }

    public static HealthLayer activeLayer(Entity entity, HealthLayerType type) {
        for (HealthLayer layer : layers(entity)) {
            if (layer.type() == type && layer.isActive()) {
                return layer;
            }
        }
        return null;
    }

    /**
     * 该实体当前是否持有某种生命层。层只在当前值大于 0 时存在，
     * 因此护盾层不存在即等价于护盾已破碎/不可用。
     */
    public static boolean hasLayer(Entity entity, HealthLayerType type) {
        return switch (type) {
            case SHIELD -> shieldAmount(entity) > 0.0F;
            case OVERFLOW -> overflowAmount(entity) > 0.0F;
        };
    }

    // ---- 统一生命层状态 API ----

    public static float shieldAmount(Entity entity) {
        return entity instanceof AttributeHealthLayerHost host ? host.getShieldAmount() : 0.0F;
    }

    public static void setShieldAmount(Entity entity, float amount) {
        if (entity instanceof AttributeHealthLayerHost host) {
            host.setShieldAmount(amount);
        }
    }

    public static float shieldCapacity(Entity entity) {
        return entity instanceof AttributeHealthLayerHost host ? host.getShieldCapacity() : 0.0F;
    }

    /** 一次性授予满额护盾层；容量为 0 时不创建。 */
    public static void grantShield(Entity entity) {
        float capacity = shieldCapacity(entity);
        if (capacity > 0.0F) {
            setShieldAmount(entity, capacity);
        }
    }

    public static void removeLayer(Entity entity, HealthLayerType type) {
        if (type == HealthLayerType.SHIELD) {
            setShieldAmount(entity, 0.0F);
        } else {
            setOverflowAmount(entity, 0.0F);
        }
    }

    public static float overflowAmount(Entity entity) {
        return entity instanceof AttributeHealthLayerHost host ? host.getOverflowAmount() : 0.0F;
    }

    public static void setOverflowAmount(Entity entity, float amount) {
        if (entity instanceof AttributeHealthLayerHost host) {
            host.setOverflowAmount(amount);
        }
    }

    public static void addOverflow(Entity entity, float amount) {
        setOverflowAmount(entity, overflowAmount(entity) + amount);
    }

    public static float overflowCapacity(Entity entity) {
        return entity instanceof AttributeHealthLayerHost host ? host.getOverflowCapacity() : 0.0F;
    }

    /**
     * 显式治疗并把超过最大生命值的部分填入溢出生命层（用于魂烬、蝴蝶等特殊治疗）。
     * 普通 {@link LivingEntity#heal(float)} 不会调用此方法，也不会填充溢出生命。
     */
    public static void healWithOverflow(LivingEntity entity, float amount) {
        if (amount <= 0.0F || !entity.isAlive()) {
            return;
        }
        float total = entity.getHealth();
        float max = entity.getMaxHealth();
        float newTotal = Math.min(max + overflowCapacity(entity), total + amount);
        entity.setHealth(Math.min(max, newTotal));
        setOverflowAmount(entity, Math.max(0.0F, newTotal - max));
        if (entity instanceof HealthLayerHooks hooks) {
            hooks.onHealed(amount);
        }
    }
}
