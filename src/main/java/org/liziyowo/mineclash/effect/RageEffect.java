package org.liziyowo.mineclash.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.warden.Warden;
import org.liziyowo.mineclash.MineClash;

public class RageEffect extends MobEffect {

    /** 每级加速量：等级 0 即为「加速 30%」。 */
    public static final double SPEED_BONUS = 0.3D;

    public RageEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9B30FF);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, MineClash.prefix("rage.movement_speed"),
                SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_SPEED, MineClash.prefix("rage.attack_speed"),
                SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }

    public static double multiplier(LivingEntity entity) {
        if (entity == null) {
            return 1D;
        }
        MobEffectInstance instance = entity.getEffect(CREffects.RAGE);
        return instance == null ? 1D : 1D + SPEED_BONUS * (instance.getAmplifier() + 1);
    }
}
