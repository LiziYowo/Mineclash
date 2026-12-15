package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;

public abstract class AbstractBarbarian extends ClashMeleeMob{

    protected AbstractBarbarian(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getPreAttackTicks() {
        return 8;
    }

    @Override
    protected int getPostAttackTicks() {
        return 10;
    }

    @Override
    protected double getAttackRange() {
        return 0.7D;
    }


    @Override
    protected DamageSource getSource() {
        return CRDamageSources.mediumAttack(this);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.COMMON;
    }

    @Override
    public boolean evolvable() {
        return true;
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.BARBARIAN_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return CRSoundEvents.KNIGHT_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.BARBARIAN_STEP.get();
    }
}
