package org.liziyowo.mineclash.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.liziyowo.mineclash.CRVisualState;
import org.liziyowo.mineclash.client.renderer.FrozenOverlay;
import org.liziyowo.mineclash.client.renderer.RageScale;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;
import org.liziyowo.mineclash.client.renderer.RageOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 给所有 GeckoLib 实体叠加状态特效层：主模型绘制完成后，用同一 {@code BakedGeoModel}
 * 再画一遍叠色（冰冻=淡蓝冰霜、狂暴=体外紫色光晕），冰冻另按碰撞盒补一圈薄壁冰壳。
 *
 * <p>直接挂钩渲染本体，不走 {@code GeoRenderLayer}（省去图层注册的间接层）；冰壳尺寸由
 * 碰撞盒（{@code getBbWidth/getBbHeight} + 余量）得出，不量模型边界。{@code isReRender}
 * 用于阻断自身发起的重绘递归。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mixin(value = GeoEntityRenderer.class, remap = false)
public abstract class GeoEntityRendererMixin {

    /**
     * 狂暴：在渲染最开始把 poseStack 放大到 1.1 倍（仅视觉，不碰碰撞箱）。
     *
     * <p>GeoLib 的缩放走 {@code nativeScale = livingEntity.getScale()} 后再
     * {@code poseStack.scale(nativeScale, nativeScale, nativeScale)}，且没有直接可调的渲染缩放入口；
     * 因此在 {@code render} 头部整体放大即可：模型与两道状态罩色（紫/蓝，都画在模型之后、同一
     * poseStack 内）会一并被放大，保持贴合。阴影不受影响（它按碰撞盒另算），属可接受范围。</p>
     */
    @Inject(method = "render", at = @At("HEAD"), remap = false, require = 0)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void mineclash$rageRenderScale(Entity entity, float entityYaw, float partialTick, PoseStack poseStack,
                                           MultiBufferSource bufferSource, int packedLight, CallbackInfo ci) {
        if (entity instanceof LivingEntity living) {
            float s = RageScale.forEntity(living);
            if (s != 1.0F) {
                poseStack.scale(s, s, s);
            }
        }
    }

    /**
     * 非桥接的 {@code actuallyRender} 描述符（T 擦除为 Entity；桥接版本多一个 GeoAnimatable 参数，
     * 必须写全描述符才能命中正确的那个）。
     */
    private static final String ACTUALLY_RENDER =
            "actuallyRender(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/Entity;"
                    + "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;"
                    + "ZFIIFFFF)V";

    @Inject(method = "actuallyRender", at = @At("TAIL"), remap = false, require = 0)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void mineclash$drawIceShell(PoseStack poseStack, Entity animatable, BakedGeoModel model,
                                        RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                        boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                                        float red, float green, float blue, float alpha, CallbackInfo ci) {
        // isReRender=true 是本方法自己发起的冰霜罩色重绘，必须跳过，否则无限递归
        if (isReRender || model == null || bufferSource == null) {
            return;
        }
        if (!(animatable instanceof LivingEntity living) || !CRVisualState.isFrozen(living) || living.isInvisible()) {
            return;
        }

        GeoEntityRenderer self = (GeoEntityRenderer) (Object) this;

        // 用实体自身贴图着色：本该透明的部位不会被染上蓝
        ResourceLocation texture = self.getTextureLocation(animatable);
        // 本体已用真实缓冲画完：用同一姿态叠一层淡蓝冰霜罩色（isReRender=true 防再进本注入点）
        int frostColor = FrozenOverlay.FROST_COLOR;
        self.actuallyRender(poseStack, animatable, model, MineClashRenderTypes.tintShell(texture),
                bufferSource, bufferSource.getBuffer(MineClashRenderTypes.tintShell(texture)),
                true, partialTick, packedLight, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.red(frostColor) / 255.0F,
                FastColor.ARGB32.green(frostColor) / 255.0F,
                FastColor.ARGB32.blue(frostColor) / 255.0F,
                FastColor.ARGB32.alpha(frostColor) / 255.0F);
        // 冰壳位置按实体自身碰撞盒换算（royale 式，见 FrozenOverlay），不再量模型边界
        FrozenOverlay.renderIceShell(bufferSource.getBuffer(MineClashRenderTypes.ICE_RENDER_TYPE), living, packedLight);
    }

    /**
     * 狂暴：把同一模型以原姿态再画一遍，叠一层紧貼身体的半透明紫色（不放大）。
     *
     * <p>注入点在 {@code actuallyRender} 尾部：此时栈已弹回外层（本体那遍的
     * {@code applyRotations} / {@code nativeScale} 不会重复叠加），且骨骼刚被本帧动画更新过，
     * 再画一遍拿到的就是同一姿态。不再做放大（旧版曾放大 8% 做成轮廓光晕），故壳层与本体重合、
     * 视觉上紧貼身体；用 {@code FULL_SKY} 让紫色在暗处也自发光。</p>
     */
    @Inject(method = "actuallyRender", at = @At("TAIL"), remap = false, require = 0)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void mineclash$drawRageShell(PoseStack poseStack, Entity animatable, BakedGeoModel model,
                                         RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                         boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                                         float red, float green, float blue, float alpha, CallbackInfo ci) {
        // isReRender=true 是本方法自己发起的紫色壳层重绘，必须跳过，否则无限递归
        if (isReRender || model == null || bufferSource == null) {
            return;
        }
        if (!(animatable instanceof LivingEntity living)) {
            return;
        }
        float rageAlpha = RageOverlay.alphaFor(living);
        if (rageAlpha <= 0.01F) {
            return;
        }

        GeoEntityRenderer self = (GeoEntityRenderer) (Object) this;
        // 用实体自身贴图着色：本该透明的部位（半透贴图等）不会被染上紫
        ResourceLocation texture = self.getTextureLocation(animatable);
        // 紧貼身体：原姿态直接重绘，不做任何放大
        poseStack.pushPose();
        int rageColor = RageOverlay.color(rageAlpha);
        self.actuallyRender(poseStack, animatable, model, MineClashRenderTypes.tintShell(texture),
                bufferSource, bufferSource.getBuffer(MineClashRenderTypes.tintShell(texture)),
                true, partialTick, LightTexture.FULL_SKY, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.red(rageColor) / 255.0F,
                FastColor.ARGB32.green(rageColor) / 255.0F,
                FastColor.ARGB32.blue(rageColor) / 255.0F,
                FastColor.ARGB32.alpha(rageColor) / 255.0F);
        poseStack.popPose();
    }
}
