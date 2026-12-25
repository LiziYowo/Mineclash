package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.Butterfly;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * 蝴蝶的自发光图层：在模型之上再叠一层加法混合的渲染，整只蝴蝶都会亮起。
 * 亮度随生命阶段变化 —— 升空阶段由暗渐亮，追人阶段保持峰值。
 */
public class ButterflyGlowLayer extends GeoRenderLayer<Butterfly> {

    private static final ResourceLocation TEXTURE = MineClash.getTextureLocation("butterfly");

    /** 刚生成时的最暗强度 —— 由暗渐亮的起点。 */
    private static final float MIN_ALPHA = 0.15F;
    /** 峰值强度：飞向皮卡的路上就停在这一档。 */
    private static final float MAX_ALPHA = 1.0F;

    /** 用 emission 着色器配加法混合的自发光图层：恒亮、不写深度、双面渲染。 */
    private static final RenderType GLOW_TYPE = MineClashRenderTypes.glowLayer(TEXTURE);

    public ButterflyGlowLayer(GeoRenderer<Butterfly> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, Butterfly animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                       MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        if (buffer == null || animatable.isInvisible()) {
            return;
        }

        int colour = getGlowColor(animatable, partialTick);
        VertexConsumer glowBuffer = bufferSource.getBuffer(GLOW_TYPE);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, GLOW_TYPE, glowBuffer,
                partialTick, LightTexture.FULL_SKY, packedOverlay,
                FastColor.ARGB32.red(colour) / 255.0F,
                FastColor.ARGB32.green(colour) / 255.0F,
                FastColor.ARGB32.blue(colour) / 255.0F,
                FastColor.ARGB32.alpha(colour) / 255.0F);
    }

    /**
     * 按生命阶段计算 additive 图层的 ARGB 颜色 —— alpha 越高，叠加的光越亮：
     * 出生后的 {@link Butterfly#RISE_TICKS} 内由暗线性渐亮，之后一路保持峰值，
     * 让它「升空时逐渐亮起、追人时全程最显眼」。
     */
    public static int getGlowColor(Butterfly animatable, float partialTick) {
        float age = animatable.tickCount + partialTick;
        float strength = age < Butterfly.RISE_TICKS
                ? MIN_ALPHA + (MAX_ALPHA - MIN_ALPHA) * (age / Butterfly.RISE_TICKS)
                : MAX_ALPHA;

        int alpha = Math.round(255.0F * strength);
        return FastColor.ARGB32.color(alpha, 0xD6, 0xE6, 0xFF);
    }
}
