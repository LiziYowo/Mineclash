// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.api.TeamColors;
import org.liziyowo.mineclash.api.TeamColors.Tracked;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** The tracker normally recaches metadata only when the simulation advances. */
@Mixin(ServerEntity.class)
public abstract class TeamPairingMixin {
    @Shadow @Final private Entity entity;
    @Shadow private List<SynchedEntityData.DataValue<?>> trackedDataValues;

    @Inject(method="sendPairingData", at=@At("HEAD"))
    private void mineclashPair(CallbackInfo ci) {
        if (entity instanceof LivingEntity unit && TeamColors.tracks(unit)) {
            ((Tracked) unit).mineclashColor(TeamColors.resolve(unit));
            if (unit.getEntityData().isDirty()) trackedDataValues = unit.getEntityData().getNonDefaultValues();
        }
    }
}
