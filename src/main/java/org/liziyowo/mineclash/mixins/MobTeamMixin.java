package org.liziyowo.mineclash.mixins;

import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import org.liziyowo.mineclash.api.TeamColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Keep team metadata independent of combat level. Non-participants never send it. */
@Mixin(Mob.class)
public abstract class MobTeamMixin implements TeamColors.Tracked {
    @Unique private static final EntityDataAccessor<Integer> MINECLASH_RGB =
            SynchedEntityData.defineId(Mob.class, EntityDataSerializers.INT);

    @Unique private boolean mineclash$follow;
    @Override public boolean mineclashFollow() { return mineclash$follow; }
    @Override public void mineclashFollow(boolean enabled) { mineclash$follow = enabled; }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void mineclash$team(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MINECLASH_RGB, TeamColors.UNASSIGNED);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void mineclash$loadLink(net.minecraft.nbt.CompoundTag tag, CallbackInfo ci) {
        // A summoned mount may be a vanilla mob. Skip all unrelated mobs on join.
        mineclash$follow = tag.contains("NeoForgeData", net.minecraft.nbt.Tag.TAG_COMPOUND)
                && org.liziyowo.mineclash.entity.ai.SummonTeams.hasLeader(tag.getCompound("NeoForgeData"));
    }

    @Override public int mineclashColor() {
        return ((Mob)(Object)this).getEntityData().get(MINECLASH_RGB);
    }

    @Override public void mineclashColor(int value) {
        ((Mob)(Object)this).getEntityData().set(MINECLASH_RGB, value);
    }

    @Override public void mineclashSendColor() {
        Mob mob = (Mob)(Object)this;
        if (mob.level() instanceof ServerLevel level) {
            // Send this field only. Never drain dirty fields belonging to other mods.
            var value = SynchedEntityData.DataValue.create(MINECLASH_RGB, mineclashColor());
            level.getChunkSource().broadcast(mob, new ClientboundSetEntityDataPacket(mob.getId(), List.of(value)));
        }
    }
}
