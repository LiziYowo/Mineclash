package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.effect.CREffects;

public class Barbarian extends AbstractBarbarian{

    public Barbarian(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 29.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.20D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D);
    }

    @Override
    protected void onSuccessfulAttack() {
        super.onSuccessfulAttack();
        if (evolved()) this.addEffect(new MobEffectInstance(CREffects.RAGE, 5 * 20));
    }
}
