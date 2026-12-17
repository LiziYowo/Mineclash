package org.liziyowo.mineclash.mixins;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRAttributes;
import org.liziyowo.mineclash.entity.health.AttributeHealthLayerHost;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerHooks;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.HealthLayerType;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 让所有 {@link LivingEntity} 都具备由属性驱动的按需生命层。
 *
 * <p>基础生命仍由原版字段保存；护盾和溢出生命以层对象的形式存在，
 * 只有当前值大于 0 时才会创建层，降到 0 时移除层。护盾上限来自
 * {@code mineclash:shield_health}，溢出生命上限为
 * {@code 最大生命值 * mineclash:overflow_health_ratio}。</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHealthLayerMixin extends Entity implements HealthLayerHost, AttributeHealthLayerHost {

    @Unique
    private static final EntityDataAccessor<Float> MINECLASH_GENERIC_SHIELD =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.FLOAT);
    @Unique
    private static final EntityDataAccessor<Float> MINECLASH_GENERIC_OVERFLOW =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.FLOAT);

    @Unique
    private static final String TAG_GENERIC_SHIELD = "MineClashShield";
    @Unique
    private static final String TAG_GENERIC_OVERFLOW = "MineClashOverflow";

    @Unique
    private double mineclash$lastShieldCapacity;
    @Unique
    private Map<HealthLayerType, HealthLayer> mineclash$layers;

    protected LivingEntityHealthLayerMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void mineclash$defineGenericHealth(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MINECLASH_GENERIC_SHIELD, 0.0F);
        builder.define(MINECLASH_GENERIC_OVERFLOW, 0.0F);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void mineclash$initGenericHealth(CallbackInfo ci) {
        float shieldCapacity = this.getShieldCapacity();
        this.mineclash$lastShieldCapacity = shieldCapacity;
        if (this.mineclash$shouldHaveShield() && shieldCapacity > 0.0F) {
            this.setShieldAmount(shieldCapacity);
        }
    }

    @Inject(method = "getHealth", at = @At("RETURN"), cancellable = true)
    private void mineclash$addGenericOverflowToHealth(CallbackInfoReturnable<Float> cir) {
        float overflow = this.getOverflowAmount();
        if (overflow > 0.0F) {
            cir.setReturnValue(cir.getReturnValue() + overflow);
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
        float overflow = this.getOverflowAmount();
        if (overflow <= 0.0F) {
            return;
        }
        // 标准治疗只恢复基础生命，不把溢出生命算进治疗结果；溢出只能由显式治疗 API 填充。
        float baseHealth = Math.max(0.0F, self.getHealth() - overflow);
        self.setHealth(Math.min(self.getMaxHealth(), baseHealth + healAmount));
        ci.cancel();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$saveGenericHealth(CompoundTag compound, CallbackInfo ci) {
        float shield = this.getShieldAmount();
        if (shield > 0.0F) {
            compound.putFloat(TAG_GENERIC_SHIELD, shield);
        }
        float overflow = this.getOverflowAmount();
        if (overflow > 0.0F) {
            compound.putFloat(TAG_GENERIC_OVERFLOW, overflow);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void mineclash$clearGenericHealth(CompoundTag compound, CallbackInfo ci) {
        // 层按需创建：读档前先清空构造阶段生成的默认层，再按存档恢复。
        this.getEntityData().set(MINECLASH_GENERIC_SHIELD, 0.0F);
        this.getEntityData().set(MINECLASH_GENERIC_OVERFLOW, 0.0F);
        if (this.mineclash$layers != null) {
            this.mineclash$layers.clear();
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mineclash$loadGenericHealth(CompoundTag compound, CallbackInfo ci) {
        if (compound.contains(TAG_GENERIC_SHIELD)) {
            this.setShieldAmount(compound.getFloat(TAG_GENERIC_SHIELD));
        }
        if (compound.contains(TAG_GENERIC_OVERFLOW)) {
            this.setOverflowAmount(compound.getFloat(TAG_GENERIC_OVERFLOW));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void mineclash$syncGenericHealthOnTick(CallbackInfo ci) {
        this.mineclash$syncAttributeHealthLayerState();
    }

    @Unique
    private void mineclash$syncAttributeHealthLayerState() {
        float shieldCapacity = this.getShieldCapacity();
        float shield = this.getShieldAmount();
        if (!this.mineclash$shouldHaveShield()) {
            if (shield > 0.0F) {
                this.setShieldAmount(0.0F);
            }
        } else if (shieldCapacity <= 0.0F) {
            if (shield > 0.0F) {
                this.setShieldAmount(0.0F);
            }
        } else if (!this.level().isClientSide()
                && this.mineclash$lastShieldCapacity <= 0.0D
                && shield <= 0.0F) {
            // 护盾容量从无到有时授予满盾；护盾被打空后容量未变化时不会自动重建。
            this.setShieldAmount(shieldCapacity);
        } else if (shield > shieldCapacity) {
            this.setShieldAmount(shieldCapacity);
        }
        this.mineclash$lastShieldCapacity = shieldCapacity;

        float overflowCapacity = this.getOverflowCapacity();
        if (this.getOverflowAmount() > overflowCapacity) {
            this.setOverflowAmount(overflowCapacity);
        }
    }

    @Override
    public List<HealthLayer> healthLayers() {
        Map<HealthLayerType, HealthLayer> layers = this.mineclash$layerMap();
        this.mineclash$reconcileLayer(layers, HealthLayerType.SHIELD, this.getShieldAmount());
        this.mineclash$reconcileLayer(layers, HealthLayerType.OVERFLOW, this.getOverflowAmount());
        return layers.isEmpty() ? List.of() : List.copyOf(layers.values());
    }

    @Unique
    private Map<HealthLayerType, HealthLayer> mineclash$layerMap() {
        if (this.mineclash$layers == null) {
            this.mineclash$layers = new EnumMap<>(HealthLayerType.class);
        }
        return this.mineclash$layers;
    }

    @Unique
    private void mineclash$reconcileLayer(Map<HealthLayerType, HealthLayer> layers, HealthLayerType type, float amount) {
        if (amount <= 0.0F) {
            layers.remove(type);
            return;
        }
        if (!layers.containsKey(type)) {
            layers.put(type, this.mineclash$createLayer(type));
        }
    }

    @Unique
    private HealthLayer mineclash$createLayer(HealthLayerType type) {
        if (type == HealthLayerType.SHIELD) {
            return SimpleHealthLayer.shield(
                    this::getShieldAmount,
                    this::getShieldCapacity,
                    this::setShieldAmount,
                    () -> true,
                    () -> true,
                    HealthLayers::defaultCanBlock,
                    this::mineclash$onShieldBlock,
                    this::mineclash$onShieldBreak
            );
        }
        return SimpleHealthLayer.overflow(
                this::getOverflowAmount,
                this::getOverflowCapacity,
                this::setOverflowAmount
        );
    }

    @Unique
    private void mineclash$onShieldBlock(DamageSource source) {
        if (this instanceof HealthLayerHooks hooks) {
            hooks.onShieldBlock(source);
        }
    }

    @Unique
    private void mineclash$onShieldBreak(DamageSource source) {
        if (this instanceof HealthLayerHooks hooks) {
            hooks.onShieldBreak(source);
        }
    }

    @Unique
    private boolean mineclash$shouldHaveShield() {
        return !(this instanceof HealthLayerHooks hooks) || hooks.shouldHaveShield();
    }

    @Override
    public float getShieldAmount() {
        return this.getEntityData().get(MINECLASH_GENERIC_SHIELD);
    }

    @Override
    public void setShieldAmount(float amount) {
        this.getEntityData().set(MINECLASH_GENERIC_SHIELD,
                Mth.clamp(amount, 0.0F, this.getShieldCapacity()));
    }

    @Override
    public float getShieldCapacity() {
        return this.mineclash$shieldMaxAttribute();
    }

    @Override
    public float getOverflowAmount() {
        return this.getEntityData().get(MINECLASH_GENERIC_OVERFLOW);
    }

    @Override
    public void setOverflowAmount(float amount) {
        this.getEntityData().set(MINECLASH_GENERIC_OVERFLOW,
                Mth.clamp(amount, 0.0F, this.getOverflowCapacity()));
    }

    @Override
    public float getOverflowCapacity() {
        return this.mineclash$self().getMaxHealth() * this.mineclash$overflowRatioAttribute();
    }

    @Unique
    private float mineclash$shieldMaxAttribute() {
        AttributeInstance instance = this.mineclash$self().getAttribute(CRAttributes.SHIELD_HEALTH);
        return instance == null ? 0.0F : (float) instance.getValue();
    }

    @Unique
    private float mineclash$overflowRatioAttribute() {
        AttributeInstance instance = this.mineclash$self().getAttribute(CRAttributes.OVERFLOW_HEALTH_RATIO);
        return instance == null ? 0.0F : Math.max(0.0F, (float) instance.getValue());
    }

    @Unique
    private LivingEntity mineclash$self() {
        return (LivingEntity) (Object) this;
    }
}
