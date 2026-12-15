package org.liziyowo.mineclash.entity.mob;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

public interface ShieldedMob {

    float getShieldHealth();

    void setShieldHealth(float amount);

    default void shieldDamage(float amount,DamageSource source) {
        if (canShieldBlock(source) && !isShieldBroken()) {
            if (amount < getShieldHealth()) {
                setShieldHealth(getShieldHealth() - amount);
                onShieldBlock(source);
            }else {
                setShieldHealth(0);
                onShieldBreak(source);
            }
        }
    }

    void onShieldBlock(DamageSource source);

    void onShieldBreak(DamageSource source);

    default boolean canShieldBlock(DamageSource source){
        return !source.is(DamageTypeTags.BYPASSES_SHIELD);
    }

    //伤害是否传递到本体
    default boolean damagePassOn(DamageSource source){
        return canShieldBlock(source);
    }

    default boolean isShieldBroken(){
        return getShieldHealth() <= 0;
    }
}
