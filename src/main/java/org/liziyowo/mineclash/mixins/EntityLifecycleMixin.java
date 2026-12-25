package org.liziyowo.mineclash.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.unit.ClashMobDefinitions;
import org.liziyowo.mineclash.unit.ClashUnit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 实体加入世界时执行：初始护盾层创建与 ClashUnit 定义应用。
 */
@Mixin(Entity.class)
public abstract class EntityLifecycleMixin {
    @Inject(method = "onAddedToWorld", at = @At("TAIL"), remap = false)
    private void mineclash$onAddedToWorld(CallbackInfo ci) {
        if ((Object) this instanceof LivingEntity living) {
            if (living instanceof HealthLayerHost host) {
                host.syncHealthLayersOnAdded();
            }
            if (ClashUnit.isUnit(living)) {
                ClashMobDefinitions.refreshIfNeeded(living);
            }
        }
    }
}
