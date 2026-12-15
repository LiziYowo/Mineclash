package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRSoundEvents;

public class SuperMiniPekka extends ClashMeleeMob {

    public SuperMiniPekka(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.ATTACK_DAMAGE, 5000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.LEGENDARY;
    }

    @Override
    protected int getPreAttackTicks() {
        return 10;
    }

    @Override
    protected int getPostAttackTicks() {
        return 11;
    }

    @Override
    protected double getAttackRange() {
        return 0.8D;
    }

    @Override
    public boolean canDisableShield() {
        return true;
    }


    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.SUPER_MINI_PEKKA_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return CRSoundEvents.MINI_PEKKA_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.MINI_PEKKA_STEP.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return CRSoundEvents.PEKKA_DEATH.get();
    }
}
