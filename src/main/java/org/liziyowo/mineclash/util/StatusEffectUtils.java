package org.liziyowo.mineclash.util;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.effect.CREffects;

/**
 * MineClash 状态效果（冻结、晕眩）相关判断与控制工具。
 */
public final class StatusEffectUtils {

    private StatusEffectUtils() {
    }

    public static boolean isFrozen(LivingEntity entity) {
        return entity != null && entity.hasEffect(CREffects.FREEZE.get());
    }

    public static boolean isStunned(LivingEntity entity) {
        return entity != null && entity.hasEffect(CREffects.STUN.get());
    }

    /**
     * 生物是否正处在热源中 —— 身上着火、浸在熔岩里，或碰撞盒接触到火方块。
     * 冰冻会被热源融化，所以对火免疫（护盾 / 烈焰人之类）的生物站在火里同样算数。
     */
    public static boolean isNearHeat(LivingEntity entity) {
        if (entity.isOnFire() || entity.isInLava()) {
            return true;
        }
        return entity.level()
                .getBlockStatesIfLoaded(entity.getBoundingBox().deflate(1.0E-6))
                .anyMatch(state -> state.is(BlockTags.FIRE));
    }

    /**
     * 冻结被热源融化：移出冰冻效果（沿用同样的服务端约束）。
     */
    public static void meltFreeze(LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }
        entity.removeEffect(CREffects.FREEZE.get());
    }
}
