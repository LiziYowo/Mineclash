package org.liziyowo.mineclash.entity.health;

import net.minecraft.world.damagesource.DamageSource;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 通过实体现有字段和回调实现的通用生命层。
 *
 * <p>实体仍然拥有自己的同步字段与存档格式，本类只负责统一伤害吸收与 HUD 描述，
 * 避免改变已有存档兼容性。</p>
 */
public final class SimpleHealthLayer implements HealthLayer {

    @FunctionalInterface
    public interface FloatSupplier {
        float get();
    }

    @FunctionalInterface
    public interface FloatConsumer {
        void accept(float value);
    }

    private final HealthLayerType type;
    private final FloatSupplier amount;
    private final FloatSupplier maxAmount;
    private final FloatConsumer setter;
    private final BooleanSupplier active;
    private final BooleanSupplier hudVisible;
    private final Predicate<DamageSource> canBlock;
    private final boolean passesExcess;
    private final Consumer<DamageSource> onBlock;
    private final Consumer<DamageSource> onBreak;

    public SimpleHealthLayer(
            HealthLayerType type,
            FloatSupplier amount,
            FloatSupplier maxAmount,
            FloatConsumer setter,
            BooleanSupplier active,
            BooleanSupplier hudVisible,
            Predicate<DamageSource> canBlock,
            boolean passesExcess,
            Consumer<DamageSource> onBlock,
            Consumer<DamageSource> onBreak
    ) {
        this.type = Objects.requireNonNull(type, "type");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.maxAmount = Objects.requireNonNull(maxAmount, "maxAmount");
        this.setter = Objects.requireNonNull(setter, "setter");
        this.active = Objects.requireNonNull(active, "active");
        this.hudVisible = Objects.requireNonNull(hudVisible, "hudVisible");
        this.canBlock = Objects.requireNonNull(canBlock, "canBlock");
        this.passesExcess = passesExcess;
        this.onBlock = Objects.requireNonNull(onBlock, "onBlock");
        this.onBreak = Objects.requireNonNull(onBreak, "onBreak");
    }

    public static SimpleHealthLayer shield(
            FloatSupplier amount,
            FloatSupplier maxAmount,
            FloatConsumer setter,
            BooleanSupplier active,
            BooleanSupplier hudVisible,
            Predicate<DamageSource> canBlock,
            Consumer<DamageSource> onBlock,
            Consumer<DamageSource> onBreak
    ) {
        return new SimpleHealthLayer(
                HealthLayerType.SHIELD,
                amount,
                maxAmount,
                setter,
                active,
                hudVisible,
                canBlock,
                false,
                onBlock,
                onBreak
        );
    }

    public static SimpleHealthLayer overflow(
            FloatSupplier amount,
            FloatSupplier maxAmount,
            FloatConsumer setter
    ) {
        return overflow(amount, maxAmount, setter, () -> amount.get() > 0.0F, () -> true);
    }

    public static SimpleHealthLayer overflow(
            FloatSupplier amount,
            FloatSupplier maxAmount,
            FloatConsumer setter,
            BooleanSupplier active,
            BooleanSupplier hudVisible
    ) {
        return new SimpleHealthLayer(
                HealthLayerType.OVERFLOW,
                amount,
                maxAmount,
                setter,
                active,
                hudVisible,
                source -> true,
                true,
                source -> {
                },
                source -> {
                }
        );
    }

    @Override
    public HealthLayerType type() {
        return type;
    }

    @Override
    public float amount() {
        return amount.get();
    }

    @Override
    public float maxAmount() {
        return maxAmount.get();
    }

    @Override
    public void setAmount(float amount) {
        setter.accept(amount);
    }

    @Override
    public boolean isActive() {
        return active.getAsBoolean();
    }

    @Override
    public boolean isHudVisible() {
        return hudVisible.getAsBoolean();
    }

    @Override
    public boolean canBlock(DamageSource source) {
        return canBlock.test(source);
    }

    @Override
    public boolean passesExcess() {
        return passesExcess;
    }

    @Override
    public void onBlock(DamageSource source) {
        onBlock.accept(source);
    }

    @Override
    public void onBreak(DamageSource source) {
        onBreak.accept(source);
    }
}
