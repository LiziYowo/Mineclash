package org.liziyowo.mineclash.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.liziyowo.mineclash.CRVisualState;
import org.liziyowo.mineclash.client.renderer.FrozenOverlay;
import org.liziyowo.mineclash.client.renderer.RageScale;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;
import org.liziyowo.mineclash.client.renderer.RageOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@OnlyIn(Dist.CLIENT)
@Mixin(LivingEntityRenderer.class)
public abstract class LivingRendererMixin {

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void mineclash$drawFrozenOverlay(LivingEntity entity, float entityYaw, float partialTicks,
                                             PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                             CallbackInfo ci) {
        mineclash$renderIce(entity, poseStack, buffer, packedLight);
        mineclash$renderRage(entity, poseStack, buffer);
    }

    @Unique
    private void mineclash$renderIce(LivingEntity entity, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (!CRVisualState.isFrozen(entity) || entity.isInvisible()) {
            return;
        }
        @SuppressWarnings("unchecked")
        LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>> renderer =
                (LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>>) (Object) this;
        EntityModel<LivingEntity> model = renderer.getModel();
        // 用实体自身贴图着色：本该透明的盔甲/第二层皮肤不会被染上蓝
        ResourceLocation texture = renderer.getTextureLocation(entity);
        // 本体已画完：叠一层同姿态的淡蓝冰霜罩色
        model.renderToBuffer(poseStack,
                buffer.getBuffer(MineClashRenderTypes.tintShell(texture)),
                packedLight, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.red(FrozenOverlay.FROST_COLOR) / 255.0F,
                FastColor.ARGB32.green(FrozenOverlay.FROST_COLOR) / 255.0F,
                FastColor.ARGB32.blue(FrozenOverlay.FROST_COLOR) / 255.0F,
                FastColor.ARGB32.alpha(FrozenOverlay.FROST_COLOR) / 255.0F);
        // 冰壳按实体碰撞盒换算（见 FrozenOverlay），不重放模型量边界
        FrozenOverlay.renderIceShell(buffer.getBuffer(MineClashRenderTypes.ICE_RENDER_TYPE), entity, packedLight);
    }

    /**
     * 狂暴：渲染缩放乘 1.1（仅视觉，不碰碰撞箱）。
     * 1.21.1 的 {@code LivingEntityRenderer.render} 已没有 {@code getRenderScale}，缩放是直接
     * {@code poseStack.scale(entity.getScale(), entity.getScale(), entity.getScale())}；
     * 故在 render 头部对 poseStack 整体乘 1.1，覆盖所有走该渲染器的生物（含玩家）。
     * 紫/蓝罩色画在同一 poseStack 内，会自动跟着放大、保持贴合。
     */
    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD")
    )
    private void mineclash$rageRenderScale(LivingEntity entity, float entityYaw, float partialTicks,
                                           PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        float s = RageScale.forEntity(entity);
        if (s != 1.0F) {
            poseStack.scale(s, s, s);
        }
    }

    @Unique
    private void mineclash$renderRage(LivingEntity entity, PoseStack poseStack, MultiBufferSource buffer) {
        float rageAlpha = RageOverlay.alphaFor(entity);
        if (rageAlpha <= 0.01F) {
            return;
        }
        @SuppressWarnings("unchecked")
        LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>> renderer =
                (LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>>) (Object) this;
        EntityModel<LivingEntity> model = renderer.getModel();
        // 用实体自身贴图着色：本该透明的盔甲/第二层皮肤不会被染上紫
        ResourceLocation texture = renderer.getTextureLocation(entity);
        // 紧貼身体（本体同姿态重绘）+ 自发光（FULL_SKY）+ 渐隐（颜色已乘 alpha）
        int rageColor = RageOverlay.color(rageAlpha);
        model.renderToBuffer(poseStack,
                buffer.getBuffer(MineClashRenderTypes.tintShell(texture)),
                LightTexture.FULL_SKY, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.red(rageColor) / 255.0F,
                FastColor.ARGB32.green(rageColor) / 255.0F,
                FastColor.ARGB32.blue(rageColor) / 255.0F,
                FastColor.ARGB32.alpha(rageColor) / 255.0F);
    }
}
