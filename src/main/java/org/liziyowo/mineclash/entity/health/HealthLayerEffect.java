package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.liziyowo.mineclash.util.AttributeCompat;

import java.util.function.Supplier;

/**
 * 挂在层定义上的行为特质。生命周期回调由生命层在服务端调用。
 */
public interface HealthLayerEffect {
    default void onAdded(Context context) {
    }

    default void onRemoved(Context context) {
    }

    /** 当前值跨越 0 时触发：usable 表示层变为可用或不可用。 */
    default void onUsabilityChanged(Context context, boolean usable) {
    }

    /** 伤害被该层部分吸收时触发。 */
    default void onBlocked(Context context, DamageSource source) {
    }

    /** 该层被伤害打空时触发；层本身仍然保留。 */
    default void onBroken(Context context, DamageSource source) {
    }

    /** 生命层回调上下文。 */
    record Context(LivingEntity entity, HealthLayer layer) {
    }

    /** 护盾格挡 / 破盾音效。 */
    final class ShieldSoundEffect implements HealthLayerEffect {
        private final Supplier<SoundEvent> blockSound;
        private final Supplier<SoundEvent> breakSound;

        public ShieldSoundEffect(Supplier<SoundEvent> blockSound, Supplier<SoundEvent> breakSound) {
            this.blockSound = blockSound;
            this.breakSound = breakSound;
        }

        @Override
        public void onBlocked(Context context, DamageSource source) {
            if (blockSound != null) {
                SoundEvent sound = blockSound.get();
                if (sound != null) {
                    context.entity().playSound(sound, 1.0F,
                            0.8F + context.entity().getRandom().nextFloat() * 0.4F);
                }
            }
        }

        @Override
        public void onBroken(Context context, DamageSource source) {
            if (breakSound != null) {
                SoundEvent sound = breakSound.get();
                if (sound != null) {
                    context.entity().playSound(sound, 1.0F, 1.0F);
                }
            }
        }
    }

    /**
     * 层可用期间（当前值大于 0）保持的瞬态属性修改器；破碎或移除时移除。
     * 读档时的层重建会重新应用。
     */
    final class WhileUsable implements HealthLayerEffect {
        private final Attribute attribute;
        private final AttributeModifier modifier;

        public WhileUsable(Attribute attribute, ResourceLocation modifierId, double amount) {
            this.attribute = attribute;
            this.modifier = new AttributeModifier(AttributeCompat.modifierUuid(modifierId), modifierId.toString(),
                    amount, AttributeModifier.Operation.ADDITION);
        }

        @Override
        public void onAdded(Context context) {
            if (context.layer().isUsable()) {
                apply(context);
            }
        }

        @Override
        public void onUsabilityChanged(Context context, boolean usable) {
            if (usable) {
                apply(context);
            } else {
                remove(context);
            }
        }

        @Override
        public void onRemoved(Context context) {
            remove(context);
        }

        private void apply(Context context) {
            AttributeInstance instance = context.entity().getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(modifier.getId());
                instance.addTransientModifier(modifier);
            }
        }

        private void remove(Context context) {
            AttributeInstance instance = context.entity().getAttribute(attribute);
            if (instance != null && instance.hasModifier(modifier)) {
                instance.removeModifier(modifier.getId());
            }
        }
    }

    /**
     * 只在层被伤害打空时添加一次永久属性修改器。
     */
    final class OnBrokenPermanent implements HealthLayerEffect {
        private final Attribute attribute;
        private final AttributeModifier modifier;

        public OnBrokenPermanent(Attribute attribute, ResourceLocation modifierId, double amount) {
            this.attribute = attribute;
            this.modifier = new AttributeModifier(AttributeCompat.modifierUuid(modifierId), modifierId.toString(),
                    amount, AttributeModifier.Operation.ADDITION);
        }

        @Override
        public void onBroken(Context context, DamageSource source) {
            AttributeInstance instance = context.entity().getAttribute(attribute);
            if (instance != null && !instance.hasModifier(modifier)) {
                instance.addPermanentModifier(modifier);
            }
        }
    }
}
