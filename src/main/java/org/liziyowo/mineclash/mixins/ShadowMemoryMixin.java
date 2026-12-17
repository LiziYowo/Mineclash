package org.liziyowo.mineclash.mixins;

import java.util.Optional;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.ExpirableValue;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.liziyowo.mineclash.entity.ai.SquadRelations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Brain.class)
abstract class ShadowMemoryMixin {
    @Inject(method = "setMemoryInternal", at = @At("HEAD"), cancellable = true)
    private void mineclash$skipSpectralTarget(MemoryModuleType<?> key, Optional<? extends ExpirableValue<?>> value,
                                                CallbackInfo ci) {
        if ((key == MemoryModuleType.ATTACK_TARGET || key == MemoryModuleType.HURT_BY_ENTITY)
                && value.isPresent() && SquadRelations.shadow(value.get().getValue())) ci.cancel();
    }
}
