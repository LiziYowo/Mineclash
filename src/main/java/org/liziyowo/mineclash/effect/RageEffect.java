package org.liziyowo.mineclash.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class RageEffect extends MobEffect {

    /** 每级加速量：等级 0 即为「加速 30%」。 */
    public static final double SPEED_BONUS = 0.3D;

    private static final String MOVEMENT_SPEED_MODIFIER_UUID = UUID.nameUUIDFromBytes(
            "mineclash:rage.movement_speed".getBytes(StandardCharsets.UTF_8)).toString();
    private static final String ATTACK_SPEED_MODIFIER_UUID = UUID.nameUUIDFromBytes(
            "mineclash:rage.attack_speed".getBytes(StandardCharsets.UTF_8)).toString();

    public RageEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9B30FF);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED_MODIFIER_UUID,
                SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_SPEED, ATTACK_SPEED_MODIFIER_UUID,
                SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }

    public static double multiplier(LivingEntity entity) {
        if (entity == null) {
            return 1D;
        }
        MobEffectInstance instance = entity.getEffect(CREffects.RAGE.get());
        return instance == null ? 1D : 1D + SPEED_BONUS * (instance.getAmplifier() + 1);
    }
}
