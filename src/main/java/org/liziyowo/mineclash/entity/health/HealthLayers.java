package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public final class HealthLayers {
    private HealthLayers() {
    }

    public static List<HealthLayer> layers(Entity entity) {
        return entity instanceof HealthLayerHost host ? host.healthLayers() : List.of();
    }

    public static HealthLayer layer(Entity entity, ResourceLocation id) {
        return entity instanceof HealthLayerHost host ? host.getLayer(id) : null;
    }

    /** 层是否存在；即使当前值为 0（已破损）也返回 true。 */
    public static boolean hasLayer(Entity entity, ResourceLocation id) {
        return entity instanceof HealthLayerHost host && host.hasLayer(id);
    }

    public static boolean isLayerUsable(Entity entity, ResourceLocation id) {
        return hasLayer(entity, id) && layerAmount(entity, id) > 0.0F;
    }

    public static boolean isLayerBroken(Entity entity, ResourceLocation id) {
        return hasLayer(entity, id) && layerAmount(entity, id) <= 0.0F;
    }

    public static float layerAmount(Entity entity, ResourceLocation id) {
        return entity instanceof HealthLayerHost host ? host.layerAmount(id) : 0.0F;
    }

    public static HealthLayer ensureLayer(LivingEntity entity, ResourceLocation id, float initialAmount) {
        return entity instanceof HealthLayerHost host ? host.ensureLayer(id, initialAmount) : null;
    }

    public static void setLayerAmount(Entity entity, ResourceLocation id, float amount) {
        if (entity instanceof HealthLayerHost host) {
            host.setLayerAmount(id, amount);
        }
    }

    public static void removeLayer(Entity entity, ResourceLocation id) {
        if (entity instanceof HealthLayerHost host) {
            host.removeLayer(id);
        }
    }

    public static float countedHealth(Entity entity) {
        return entity instanceof HealthLayerHost host ? host.countedHealth() : 0.0F;
    }

    /**
     * 显式治疗并把超过最大生命值的部分填入过量生命层（用于魂烬、蝴蝶等特殊治疗）。
     * 普通 {@link LivingEntity#heal(float)} 不会调用此方法，也不会填充过量生命。
     */
    public static void healWithExcess(LivingEntity entity, float amount) {
        if (amount <= 0.0F || !entity.isAlive()) {
            return;
        }
        ResourceLocation id = entity instanceof HealthLayerHooks hooks
                ? hooks.excessLayerId()
                : HealthLayerDefinitions.GENERIC_EXCESS;
        HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
        if (definition == null) {
            return;
        }
        float counted = countedHealth(entity);
        float base = Math.max(0.0F, entity.getHealth() - counted);
        float max = entity.getMaxHealth();
        float healedBase = Math.min(max, base + amount);
        float remaining = amount - (healedBase - base);
        HealthLayer target = layer(entity, id);
        float oldTarget = target == null ? 0.0F : target.amount();
        float targetNew = Math.min(definition.capacity().get(entity), oldTarget + Math.max(0.0F, remaining));
        entity.setHealth(healedBase);
        if (target == null) {
            if (targetNew > 0.0F) {
                ensureLayer(entity, id, targetNew);
            }
        } else {
            setLayerAmount(entity, id, targetNew);
        }
        if (entity instanceof HealthLayerHooks hooks) {
            hooks.onHealed(amount);
        }
    }

    /**
     * 定义驱动的通用生命层实现；数值由实体上的层集合保存，层实例只作为操作视图。
     */
    public static final class AttributeHealthLayer implements HealthLayer {
        private final LivingEntity owner;
        private final HealthLayerDefinition definition;

        public AttributeHealthLayer(LivingEntity owner, HealthLayerDefinition definition) {
            this.owner = owner;
            this.definition = definition;
        }

        @Override
        public HealthLayerDefinition definition() {
            return definition;
        }

        @Override
        public float amount() {
            return layerAmount(owner, id());
        }

        @Override
        public float capacity() {
            return definition.capacity().get(owner);
        }

        @Override
        public void setAmount(float amount) {
            setLayerAmount(owner, id(), amount);
        }

        @Override
        public void onBlocked(DamageSource source) {
            if (owner.level().isClientSide) {
                return;
            }
            HealthLayerEffect.Context context = new HealthLayerEffect.Context(owner, this);
            for (HealthLayerEffect effect : definition.effects()) {
                effect.onBlocked(context, source);
            }
        }

        @Override
        public void onBroken(DamageSource source) {
            if (owner.level().isClientSide) {
                return;
            }
            HealthLayerEffect.Context context = new HealthLayerEffect.Context(owner, this);
            for (HealthLayerEffect effect : definition.effects()) {
                effect.onBroken(context, source);
            }
        }

        public void onAdded() {
            if (owner.level().isClientSide) {
                return;
            }
            HealthLayerEffect.Context context = new HealthLayerEffect.Context(owner, this);
            for (HealthLayerEffect effect : definition.effects()) {
                effect.onAdded(context);
            }
        }

        public void onUsabilityChanged(boolean usable) {
            if (owner.level().isClientSide) {
                return;
            }
            HealthLayerEffect.Context context = new HealthLayerEffect.Context(owner, this);
            for (HealthLayerEffect effect : definition.effects()) {
                effect.onUsabilityChanged(context, usable);
            }
        }

        public void onRemoved() {
            if (owner.level().isClientSide) {
                return;
            }
            HealthLayerEffect.Context context = new HealthLayerEffect.Context(owner, this);
            for (HealthLayerEffect effect : definition.effects()) {
                effect.onRemoved(context);
            }
        }
    }

    /** 先按受击者等级减伤，再依次扣除各层，返回本体承受的伤害。 */
    public static float absorb(List<HealthLayer> layers, DamageSource source, float incoming, double targetMultiplier) {
        // 护盾、溢出生命和本体必须使用同一种单位。外部已缩放的实体传入 1。
        float damage = (float) (incoming / targetMultiplier);
        for (HealthLayer layer : layers) {
            if (damage <= 0) break;
            if (!layer.isUsable() || !layer.canBlock(source)) continue;
            float available = layer.amount();
            if (available <= 0) continue;
            if (damage < available) {
                layer.setAmount(available - damage);
                layer.onBlocked(source);
                return 0;
            }
            layer.setAmount(0);
            layer.onBroken(source);
            if (!layer.passesExcess()) return 0;
            damage -= available;
        }
        return damage;
    }
}
