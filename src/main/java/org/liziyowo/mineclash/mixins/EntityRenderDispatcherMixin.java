package org.liziyowo.mineclash.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.liziyowo.mineclash.client.renderer.HealthBarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在实体渲染主循环内（{@code EntityRenderDispatcher#render} 调用完具体 renderer 之后）
 * 绘制血条文字层（等级牌与生命数字）。
 *
 * <p>必须走 Mixin：等级数字要用原版文字管线，Iris 只在实体渲染主循环内更新其 uniforms，
 * {@code AFTER_TRANSLUCENT_BLOCKS} 阶段文字不可见；而 GeckoLib 的 {@code GeoEntityRenderer}
 * 直接继承 {@code EntityRenderer}，不经过 {@code LivingEntityRenderer#render}，故只有注入
 * 此处才能覆盖所有生物。</p>
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {

    /**
     * @param entity      当前渲染的实体
     * @param poseStack   已定位到实体位置（含 renderOffset）
     * @param partialTick 帧间插值
     */
    @Inject(
            method = "render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
                    shift = At.Shift.AFTER
            )
    )
    private void mineclash$afterEntityRender(
            Entity entity,
            double x,
            double y,
            double z,
            float yaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            CallbackInfo ci
    ) {
        HealthBarRenderer.hookRenderBadge(entity, poseStack, bufferSource, partialTick);
    }
}
