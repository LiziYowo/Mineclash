package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.entity.ai.SquadRelations;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 监守者还有独立的愤怒名单。只挡住这里的幽灵，其他目标交给原版。 */
@Mixin(Warden.class)
abstract class WardenTargetMixin {
    @Inject(method = "canTargetEntity", at = @At("HEAD"), cancellable = true)
    private void mineclash$ignoreGhost(Entity candidate, CallbackInfoReturnable<Boolean> cir) {
        if (SquadRelations.shadow(candidate)) cir.setReturnValue(false);
    }

    // hurt 在父类返回后还会直接锁定伤害来源，并重置音波冷却。
    @Inject(method = "setAttackTarget", at = @At("HEAD"), cancellable = true)
    private void mineclash$ignoreGhostStrike(LivingEntity candidate, CallbackInfo ci) {
        if (SquadRelations.shadow(candidate)) ci.cancel();
    }
}
