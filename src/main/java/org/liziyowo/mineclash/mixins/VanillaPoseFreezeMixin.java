package org.liziyowo.mineclash.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.CRVisualState;
import org.liziyowo.mineclash.client.VanillaPoseFreezeState;
import org.liziyowo.mineclash.client.VanillaPoseFreezeState.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 只替换定格时的姿态参数。每条路径都调用一次 next，让同一位置的其他模组继续处理。
 * 取样放在 setupAnim，渲染被 Pre 事件取消时，实体不会提前消耗解冻帧。
 */
@Mixin(LivingEntityRenderer.class)
public abstract class VanillaPoseFreezeMixin {
    private static final String RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private void mineclash$freezeVanillaPose(EntityModel<?> model, Entity entity, float swing, float amount,
                                              float age, float yaw, float pitch, Operation<Void> next) {
        if (entity instanceof LivingEntity living && living instanceof Holder holder) {
            VanillaPoseFreezeState pose = holder.mineclash$pose();
            if (CRVisualState.isFrozen(living) || CRVisualState.isStunned(living)) {
                if (pose == null) {
                    pose = new VanillaPoseFreezeState(swing, amount, age);
                    holder.mineclash$pose(pose);
                }
                next.call(model, entity, pose.swing(), pose.amount(), pose.age(), yaw, pitch);
                return;
            }
            if (pose != null) {
                // 先释放，这一帧的盔甲和手持物也要立刻跟上主体。
                holder.mineclash$pose(null);
                VanillaPoseFreezeState.resume(() -> next.call(model, entity, swing, amount, age, yaw, pitch));
                return;
            }
        }
        next.call(model, entity, swing, amount, age, yaw, pitch);
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"))
    private void mineclash$freezeVanillaLayers(RenderLayer<?, ?> layer, PoseStack stack, MultiBufferSource buffers,
                                                int light, Entity entity, float swing, float amount, float partialTick,
                                                float age, float yaw, float pitch, Operation<Void> next) {
        VanillaPoseFreezeState pose = entity instanceof Holder holder ? holder.mineclash$pose() : null;
        if (pose != null) {
            swing = pose.swing();
            amount = pose.amount();
            age = pose.age();
        }
        next.call(layer, stack, buffers, light, entity, swing, amount, partialTick, age, yaw, pitch);
    }
}
