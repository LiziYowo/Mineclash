// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.api.TeamColors;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Units beyond simulation distance can still be visible. Resolve affected members only. */
@Mixin(ServerScoreboard.class)
public abstract class TeamChangeMixin {
    @Shadow @Final private MinecraftServer server;

    @Inject(method="addPlayerToTeam", at=@At("RETURN"))
    private void mineclashJoined(String entry, PlayerTeam team, CallbackInfoReturnable<Boolean> ci) {
        if (ci.getReturnValueZ()) mineclashMember(entry);
    }

    @Inject(method="removePlayerFromTeam(Ljava/lang/String;Lnet/minecraft/world/scores/PlayerTeam;)V", at=@At("RETURN"))
    private void mineclashLeft(String entry, PlayerTeam team, CallbackInfo ci) {
        mineclashMember(entry);
    }

    @Inject(method={"onTeamChanged", "onTeamRemoved"}, at=@At("RETURN"))
    private void mineclashTeamUpdated(PlayerTeam team, CallbackInfo ci) {
        for (String name : team.getPlayers()) mineclashMember(name);
    }

    @Unique
    private void mineclashMember(String name) {
        // Scoreboards may also contain player names and arbitrary fake entries.
        if (TeamColors.shared() || name.length() != 36 || name.charAt(8) != '-' || !server.isSameThread()) return;
        UUID id;
        try { id = UUID.fromString(name); }
        catch (IllegalArgumentException invalid) { return; }
        for (var world : server.getAllLevels()) {
            if (world.getEntity(id) instanceof LivingEntity unit) {
                // Active units use the ordinary end-of-tick update and vanilla tracker.
                if (TeamColors.tracks(unit) && !unit.isRemoved() && !world.isPositionEntityTicking(unit.blockPosition())) TeamColors.refresh(unit);
                break;
            }
        }
    }
}
