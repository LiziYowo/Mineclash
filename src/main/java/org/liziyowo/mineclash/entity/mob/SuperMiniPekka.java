package org.liziyowo.mineclash.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRSoundEvents;

public class SuperMiniPekka extends ClashMeleeMob {

    public SuperMiniPekka(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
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
