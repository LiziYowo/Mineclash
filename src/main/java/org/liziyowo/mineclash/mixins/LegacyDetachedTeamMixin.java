package org.liziyowo.mineclash.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Team;
import org.liziyowo.mineclash.entity.ai.SummonTeams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Beta 6 predates the optional detached predicate in cards/v1 and otherwise falls
 * back to the controller's colour after an explicit /team leave. Do not intercept
 * any assigned team, other mod's units, or automatic following.
 */
@Pseudo
@Mixin(targets = "dev.royalespells.SummonTeams", remap = false)
abstract class LegacyDetachedTeamMixin {
    @Inject(method = "team(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/scores/Team;",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void mineclash$leave(Entity unit, CallbackInfoReturnable<Team> ci) {
        if (unit != null && unit.getTeam() == null && SummonTeams.detached(unit)) ci.setReturnValue(null);
    }
}
