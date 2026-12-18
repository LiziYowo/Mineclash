package org.liziyowo.mineclash.mixins;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRAttributes;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinition;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinitions;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinitions;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.HealthLayers.AttributeHealthLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 为所有 {@link LivingEntity} 提供按需、按 ID 区分的动态生命层集合。
 *
 * <p>基础生命仍由原版字段保存。层集合以 {@code ResourceLocation -> amount} 的形式同步和持久化；
 * 当前值为 0 的层仍然存在，只有实体逻辑显式移除层时才会消失。</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHealthLayerMixin extends Entity implements HealthLayerHost {

    @Unique
    private static final EntityDataAccessor<CompoundTag> MINECLASH_LAYERS =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.COMPOUND_TAG);
    @Unique
    private static final String TAG_LAYERS = "MineClashLayers";

    @Unique
    private Map<ResourceLocation, AttributeHealthLayer> mineclash$layerViews;

    protected LivingEntityHealthLayerMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void mineclash$defineLayers(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MINECLASH_LAYERS, new CompoundTag());
    }

    @Inject(method = "getHealth", at = @At("RETURN"), cancellable = true)
    private void mineclash$addCountedLayerHealth(CallbackInfoReturnable<Float> cir) {
        float counted = this.countedHealth();
        if (counted > 0.0F) {
            cir.setReturnValue(cir.getReturnValue() + counted);
        }
    }

    @Inject(method = "heal", at = @At("HEAD"), cancellable = true)
    private void mineclash$handleHeal(float healAmount, CallbackInfo ci) {
        if (healAmount <= 0.0F) {
            return;
        }
        if (this instanceof HealthLayerHooks hooks) {
            hooks.onHealed(healAmount);
        }
        LivingEntity self = this.mineclash$self();
        if (self.getHealth() <= 0.0F) {
            return;
        }
        float counted = this.countedHealth();
        if (counted <= 0.0F) {
            return;
        }
        // 标准治疗只恢复基础生命，不把过量生命算进治疗结果；过量生命只能由显式治疗 API 填充。
        float baseHealth = Math.max(0.0F, self.getHealth() - counted);
        self.setHealth(Math.min(self.getMaxHealth(), baseHealth + healAmount));
        ci.cancel();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$saveLayers(CompoundTag compound, CallbackInfo ci) {
        CompoundTag layers = this.mineclash$currentLayerTag();
        if (!layers.isEmpty()) {
            compound.put(TAG_LAYERS, layers.copy());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void mineclash$clearLayersBeforeLoad(CompoundTag compound, CallbackInfo ci) {
        this.mineclash$clearLayerState();
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$loadLayers(CompoundTag compound, CallbackInfo ci) {
        if (compound.contains(TAG_LAYERS)) {
            this.getEntityData().set(MINECLASH_LAYERS, compound.getCompound(TAG_LAYERS).copy());
        }
        // 服务端读档后重建视图，触发层的 onAdded 特质（如护盾可用期间属性修改器）。
        this.healthLayers();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void mineclash$tickLayers(CallbackInfo ci) {
        if (this.level().isClientSide) {
            return;
        }
        this.mineclash$syncShieldLayer();
        for (HealthLayer layer : this.healthLayers()) {
            float capacity = layer.capacity();
            if (layer.amount() > capacity) {
                layer.setAmount(capacity);
            }
        }
    }

    @Unique
    private void mineclash$syncShieldLayer() {
        ResourceLocation id;
        boolean allowed;
        if (this instanceof HealthLayerHooks hooks) {
            id = hooks.shieldLayerId();
            allowed = hooks.shouldHaveShield();
        } else {
            id = HealthLayerDefinitions.GENERIC_SHIELD;
            allowed = true;
        }
        HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
        float capacity = definition == null ? 0.0F : definition.capacity().get(this.mineclash$self());
        if (!allowed || capacity <= 0.0F) {
            if (this.hasLayer(id)) {
                this.removeLayer(id);
            }
            return;
        }
        HealthLayer layer = this.getLayer(id);
        if (layer == null) {
            this.ensureLayer(id, capacity);
        } else if (layer.amount() > capacity) {
            layer.setAmount(capacity);
        }
    }

    @Override
    public List<HealthLayer> healthLayers() {
        Map<ResourceLocation, AttributeHealthLayer> views = this.mineclash$layerMap();
        CompoundTag tag = this.mineclash$currentLayerTag();

        if (!views.isEmpty()) {
            List<ResourceLocation> stale = new ArrayList<>();
            for (ResourceLocation id : views.keySet()) {
                if (!tag.contains(id.toString())) {
                    stale.add(id);
                }
            }
            for (ResourceLocation id : stale) {
                AttributeHealthLayer layer = views.remove(id);
                if (layer != null) {
                    layer.onRemoved();
                }
            }
        }

        List<ResourceLocation> ids = new ArrayList<>();
        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null && HealthLayerDefinitions.get(id) != null) {
                ids.add(id);
            }
        }
        ids.sort(Comparator.comparingInt((ResourceLocation id) -> HealthLayerDefinitions.get(id).priority())
                .thenComparing(ResourceLocation::toString));

        List<HealthLayer> layers = new ArrayList<>(ids.size());
        for (ResourceLocation id : ids) {
            AttributeHealthLayer layer = views.get(id);
            if (layer == null) {
                HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
                layer = new AttributeHealthLayer(this.mineclash$self(), definition);
                views.put(id, layer);
                layer.onAdded();
            }
            layers.add(layer);
        }
        return layers;
    }

    @Override
    public boolean hasLayer(ResourceLocation id) {
        return this.mineclash$currentLayerTag().contains(id.toString());
    }

    @Override
    public HealthLayer getLayer(ResourceLocation id) {
        if (!this.hasLayer(id)) {
            return null;
        }
        AttributeHealthLayer layer = this.mineclash$layerMap().get(id);
        if (layer != null) {
            return layer;
        }
        HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
        if (definition == null) {
            return null;
        }
        layer = new AttributeHealthLayer(this.mineclash$self(), definition);
        this.mineclash$layerMap().put(id, layer);
        layer.onAdded();
        return layer;
    }

    @Override
    public HealthLayer ensureLayer(ResourceLocation id, float initialAmount) {
        if (this.level().isClientSide) {
            return this.getLayer(id);
        }
        HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
        if (definition == null) {
            return null;
        }
        if (this.hasLayer(id)) {
            return this.getLayer(id);
        }
        AttributeHealthLayer layer = new AttributeHealthLayer(this.mineclash$self(), definition);
        this.mineclash$layerMap().put(id, layer);
        CompoundTag updated = this.mineclash$currentLayerTag().copy();
        updated.putFloat(id.toString(), Mth.clamp(initialAmount, 0.0F, definition.capacity().get(this.mineclash$self())));
        this.getEntityData().set(MINECLASH_LAYERS, updated);
        layer.onAdded();
        return layer;
    }

    @Override
    public void setLayerAmount(ResourceLocation id, float amount) {
        if (this.level().isClientSide) {
            return;
        }
        HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
        if (definition == null) {
            return;
        }
        if (!this.hasLayer(id)) {
            if (amount > 0.0F) {
                this.ensureLayer(id, amount);
            }
            return;
        }
        HealthLayer layer = this.getLayer(id);
        if (layer == null) {
            return;
        }
        float oldAmount = this.layerAmount(id);
        float newAmount = Mth.clamp(amount, 0.0F, definition.capacity().get(this.mineclash$self()));
        if (oldAmount == newAmount) {
            return;
        }
        CompoundTag updated = this.mineclash$currentLayerTag().copy();
        updated.putFloat(id.toString(), newAmount);
        this.getEntityData().set(MINECLASH_LAYERS, updated);
        boolean oldUsable = oldAmount > 0.0F;
        boolean newUsable = newAmount > 0.0F;
        if (oldUsable != newUsable) {
            ((AttributeHealthLayer) layer).onUsabilityChanged(newUsable);
        }
    }

    @Override
    public void removeLayer(ResourceLocation id) {
        if (this.level().isClientSide || !this.hasLayer(id)) {
            return;
        }
        AttributeHealthLayer layer = this.mineclash$layerMap().get(id);
        if (layer != null) {
            layer.onRemoved();
        }
        this.mineclash$layerMap().remove(id);
        CompoundTag updated = this.mineclash$currentLayerTag().copy();
        updated.remove(id.toString());
        this.getEntityData().set(MINECLASH_LAYERS, updated);
    }

    @Override
    public float layerAmount(ResourceLocation id) {
        CompoundTag tag = this.mineclash$currentLayerTag();
        return tag.contains(id.toString()) ? tag.getFloat(id.toString()) : 0.0F;
    }

    @Override
    public float countedHealth() {
        float total = 0.0F;
        CompoundTag tag = this.mineclash$currentLayerTag();
        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) {
                continue;
            }
            HealthLayerDefinition definition = HealthLayerDefinitions.get(id);
            if (definition != null && definition.countsAsHealth()) {
                total += Math.max(0.0F, tag.getFloat(key));
            }
        }
        return total;
    }

    @Override
    public void syncHealthLayersOnAdded() {
        if (!this.level().isClientSide) {
            this.mineclash$syncShieldLayer();
        }
    }

    @Unique
    private CompoundTag mineclash$currentLayerTag() {
        return this.getEntityData().get(MINECLASH_LAYERS);
    }

    @Unique
    private Map<ResourceLocation, AttributeHealthLayer> mineclash$layerMap() {
        if (this.mineclash$layerViews == null) {
            this.mineclash$layerViews = new LinkedHashMap<>();
        }
        return this.mineclash$layerViews;
    }

    @Unique
    private void mineclash$clearLayerState() {
        if (this.mineclash$layerViews != null) {
            if (!this.level().isClientSide) {
                for (AttributeHealthLayer layer : this.mineclash$layerViews.values()) {
                    layer.onRemoved();
                }
            }
            this.mineclash$layerViews.clear();
        }
        this.getEntityData().set(MINECLASH_LAYERS, new CompoundTag());
    }

    @Unique
    private LivingEntity mineclash$self() {
        return (LivingEntity) (Object) this;
    }
}
