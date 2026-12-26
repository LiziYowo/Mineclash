// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.entity.ai.SummonTeams;
import org.liziyowo.mineclash.api.TeamColors;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerTeam.class)
public abstract class TeamSlotMixin implements TeamColors.Slot, SummonTeams.Group {
    @Unique private boolean mineclash$temporary;
    @Override public boolean mineclashTemporary() { return mineclash$temporary; }
    @Override public void mineclashTemporary(boolean value) { mineclash$temporary = value; }
    @Unique private int mineclash$override = TeamColors.COLORLESS;
    @Override public int mineclashOverride() { return mineclash$override; }
    @Override public void mineclashOverride(int value) { mineclash$override = value; }
}
