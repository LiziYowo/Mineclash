package org.liziyowo.mineclash.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.liziyowo.mineclash.client.renderer.CardDeploymentRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 只对实体渲染调用加垂直偏移，让模板实体看起来从天上落下来；阴影、碰撞箱和实际坐标
 * 保持在原地面位置。偏移对所有渲染器生效，包括 GeckoLib、原版和其他模组的实体渲染器。
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render("
                            + "Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            )
    )
    private void mineclash$renderCardDeploymentFall(EntityRenderer<?> renderer, Entity entity, float entityYaw,
                                                    float partialTick, PoseStack poseStack,
                                                    MultiBufferSource buffer, int packedLight,
                                                    Operation<Void> original) {
        float offset = CardDeploymentRender.fallOffset(entity, partialTick);
        if (offset <= 0.0F) {
            original.call(renderer, entity, entityYaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0D, offset, 0.0D);
        try {
            original.call(renderer, entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        } finally {
            poseStack.popPose();
        }
    }
}
