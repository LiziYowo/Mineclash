package org.liziyowo.mineclash.mixins;

import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.mob.KnightZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1 的 {@code LivingEntity#getCurrentSwingDuration()} 是 private，无法直接
 * override；在方法返回时把 KnightZombie 的挥臂时长替换成 1.21.1 中覆盖得到的 12。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySwingDurationMixin {

    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void mineclash$knightZombieSwingDuration(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof KnightZombie) {
            cir.setReturnValue(12);
        }
    }
}
