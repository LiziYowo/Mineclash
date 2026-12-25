package org.liziyowo.mineclash.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.liziyowo.mineclash.CRVisualState;
import org.liziyowo.mineclash.client.VanillaPoseFreezeState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 原版（非 GeckoLib）渲染管线的动画定格。
 *
 * <p>原版姿势由 {@code LivingEntityRenderer.render} 每帧把 limbSwing / limbSwingAmount /
 * ageInTicks 等输入喂给 {@code EntityModel.setupAnim} 与各 {@code RenderLayer} 现算
 * （数据驱动生物的 {@code AnimationState} 也据此推进）。把这几个输入钳在效果生效那一刻，
 * 主体与所有层便一并定格，解除后从定格帧无缝续播。</p>
 *
 * <p>注入点选 {@code setupAnim} / {@code RenderLayer.render} 而非方法头：{@code render}
 * 开头有 {@code RenderLivingEvent.Pre} 取消的提前 return，方法头管理状态会在取消路径上
 * 留下脏快照。监守者触须/发光等少量程序式分量直接读 {@code tickCount}，定格期间仍可能微动。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mixin(LivingEntityRenderer.class)
public abstract class VanillaPoseFreezeMixin {

    /** 渲染描述符（T 擦除为 LivingEntity）。 */
    private static final String RENDER = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    /** 冻结主体姿势：钳制传给 {@code model.setupAnim} 的三个关键输入。 */
    @Redirect(
            method = RENDER,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"
            )
    )
    private void mineclash$freezeVanillaPose(EntityModel<?> model, Entity entity,
                                             float limbSwing, float limbSwingAmount, float ageInTicks,
                                             float netHeadYaw, float headPitch) {
        if (entity instanceof LivingEntity living) {
            boolean locked = CRVisualState.isFrozen(living) || CRVisualState.isStunned(living);
            VanillaPoseFreezeState.PoseLock lock = VanillaPoseFreezeState.get(living);
            if (locked) {
                if (lock == null) {
                    lock = VanillaPoseFreezeState.create(living);
                }
                if (!lock.captured) {
                    // 定格首帧：记录即目标，原值渲染
                    lock.capture(limbSwing, limbSwingAmount, ageInTicks);
                } else {
                    // 后续帧：喂定格常量
                    limbSwing = lock.limbSwing;
                    limbSwingAmount = lock.limbSwingAmount;
                    ageInTicks = lock.ageInTicks;
                }
            } else if (lock != null) {
                // 解除当帧：让 AnimationState 时钟无缝续播
                VanillaPoseFreezeState.RESUME_CONTEXT.set(Boolean.TRUE);
            }
        }
        ((EntityModel) model).setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    /** 冻结各 RenderLayer（盔甲、手持物等）的姿势输入（层内部会再用同组参数调 setupAnim）。 */
    @Redirect(
            method = RENDER,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"
            )
    )
    private void mineclash$freezeVanillaLayers(RenderLayer<?, ?> layer, PoseStack poseStack, MultiBufferSource buffer,
                                               int packedLight, Entity entity,
                                               float limbSwing, float limbSwingAmount, float partialTick,
                                               float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity instanceof LivingEntity living) {
            VanillaPoseFreezeState.PoseLock lock = VanillaPoseFreezeState.get(living);
            if (lock != null && lock.captured) {
                limbSwing = lock.limbSwing;
                limbSwingAmount = lock.limbSwingAmount;
                ageInTicks = lock.ageInTicks;
            }
        }
        ((RenderLayer) layer).render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
    }

    /** 方法结束：清理恢复上下文，并在解除后移除每实体快照。 */
    @Inject(method = RENDER, at = @At("TAIL"))
    private void mineclash$endVanillaPoseFreeze(LivingEntity entity, float entityYaw, float partialTicks,
                                                PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                                CallbackInfo ci) {
        VanillaPoseFreezeState.clearResume();
        if (VanillaPoseFreezeState.get(entity) != null
                && !(CRVisualState.isFrozen(entity) || CRVisualState.isStunned(entity))) {
            VanillaPoseFreezeState.remove(entity);
        }
    }
}
