package org.liziyowo.mineclash;

import net.minecraft.world.entity.LivingEntity;

public interface CRVisualState {
    boolean frozen();

    boolean stunned();

    boolean raged();

    static boolean isFrozen(LivingEntity e) {
        return e instanceof CRVisualState s && s.frozen();
    }

    static boolean isStunned(LivingEntity e) {
        return e instanceof CRVisualState s && s.stunned();
    }

    static boolean isRaged(LivingEntity e) {
        return e instanceof CRVisualState s && s.raged();
    }
}
