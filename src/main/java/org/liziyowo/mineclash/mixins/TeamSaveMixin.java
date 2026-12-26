// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.entity.ai.SummonTeams;
import org.liziyowo.mineclash.api.TeamColors;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.ScoreboardSaveData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Follow the vanilla team record's save, deletion and recreation lifecycle. */
@Mixin(ScoreboardSaveData.class)
public abstract class TeamSaveMixin {
    @Shadow @Final private Scoreboard scoreboard;
    @Unique private static final String MINECLASH_RGB = "mineclash:team_rgb";

    @Inject(method = "saveTeams", at = @At("RETURN"))
    private void mineclashSaveTeams(CallbackInfoReturnable<ListTag> ci) {
        ListTag rows = ci.getReturnValue();
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.getCompound(i);
            var team = scoreboard.getPlayerTeam(row.getString("Name"));
            if (team == null) continue;
            if (((SummonTeams.Group) team).mineclashTemporary()) row.putBoolean(SummonTeams.TEMPORARY, true);
            if (TeamColors.shared()) continue;
            int rgb = TeamColors.override(team);
            if (TeamColors.valid(rgb)) row.putInt(MINECLASH_RGB, rgb);
        }
    }

    // Prepare the active owner's key before either mod deserializes its slots.
    // Only that owner writes it on the next save, including after a /team deletion.
    @Inject(method = "loadTeams", at = @At("HEAD"))
    private void mineclashLoadTeams(ListTag rows, net.minecraft.core.HolderLookup.Provider lookup, CallbackInfo ci) {
        String owner = TeamColors.storageKey();
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.getCompound(i);
            if (row.contains(owner, Tag.TAG_INT)) continue;
            for (String key : java.util.List.of(MINECLASH_RGB, "clashspell:team_rgb", "royalespells:team_rgb")) {
                if (row.contains(key, Tag.TAG_INT) && TeamColors.valid(row.getInt(key))) {
                    row.putInt(owner, row.getInt(key));
                    break;
                }
            }
        }
    }

    @Inject(method = "loadTeams", at = @At("RETURN"))
    private void mineclashBindTeams(ListTag rows, net.minecraft.core.HolderLookup.Provider lookup, CallbackInfo ci) {
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.getCompound(i);
            var team = scoreboard.getPlayerTeam(row.getString("Name"));
            if (team == null) continue;
            ((SummonTeams.Group) team).mineclashTemporary(row.getBoolean(SummonTeams.TEMPORARY));
            if (TeamColors.shared() || !row.contains(MINECLASH_RGB, Tag.TAG_INT)) continue;
            int rgb = row.getInt(MINECLASH_RGB);
            if (TeamColors.valid(rgb)) ((TeamColors.Slot) team).mineclashOverride(rgb);
        }
    }
}
