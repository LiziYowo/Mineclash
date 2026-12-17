package org.liziyowo.mineclash.mixins;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.client.VanillaPoseFreezeState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** 角色离开世界时直接丢弃快照。实体 ID 即使在新世界里重复使用也互不影响。 */
@Mixin(LivingEntity.class)
public abstract class ClientPoseHolderMixin implements VanillaPoseFreezeState.Holder {
    @Unique
    private @Nullable VanillaPoseFreezeState mineclash$pose;

    @Override
    public @Nullable VanillaPoseFreezeState mineclash$pose() {
        return mineclash$pose;
    }

    @Override
    public void mineclash$pose(@Nullable VanillaPoseFreezeState pose) {
        mineclash$pose = pose;
    }
}
