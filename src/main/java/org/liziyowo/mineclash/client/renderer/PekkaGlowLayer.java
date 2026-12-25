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
import org.liziyowo.mineclash.entity.mob.Pekka;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.List;

public class PekkaGlowLayer extends GeoRenderLayer<Pekka> {

    /** 发光骨骼的识别标记 —— 名字里含该字段的骨骼都会发光。 */
    private static final String GLOW_MARKER = "ysmGlow";

    private static final ResourceLocation TEXTURE = MineClash.getTextureLocation("evolved_pekka");

    private static final RenderType GLOW_TYPE = MineClashRenderTypes.glowLayer(TEXTURE);

    private static final float IDLE_STRENGTH = 0.35F;

    private static final float PEAK_STRENGTH = 2.0F;
    private static final int GLOW_RED = 0x99;
    private static final int GLOW_GREEN = 0x12;
    private static final int GLOW_BLUE = 0xB1;
    private static final float MIN_PASS_STRENGTH = 0.02F;

    public PekkaGlowLayer(GeoRenderer<Pekka> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, Pekka animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                       MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        if (buffer == null || animatable.isInvisible()) {
            return;
        }

        float strength = getGlowStrength(animatable, partialTick);
        if (strength <= MIN_PASS_STRENGTH) {
            return;
        }

        List<GeoBone> roots = bakedModel.topLevelBones();
        VertexConsumer glowBuffer = bufferSource.getBuffer(GLOW_TYPE);

        try {
            for (GeoBone root : roots) {
                applyVisibility(root, false);
            }
            // 整数部分是整趟满亮，尾数再补一趟半亮。reRender 自带 push/popPose，多趟不会累积变换
            int fullPasses = (int) strength;
            for (int i = 0; i < fullPasses; i++) {
                reRenderGlow(animatable, poseStack, bufferSource, bakedModel, glowBuffer, partialTick, packedOverlay, 255);
            }
            float remainder = strength - fullPasses;
            if (remainder > MIN_PASS_STRENGTH) {
                reRenderGlow(animatable, poseStack, bufferSource, bakedModel, glowBuffer, partialTick, packedOverlay,
                        Math.round(255.0F * remainder));
            }
        } finally {
            for (GeoBone root : roots) {
                restoreVisibility(root);
            }
        }
    }

    /** 叠一趟自发光。用 reRender 而非自己遍历骨骼：姿态与本体完全一致。 */
    private void reRenderGlow(Pekka animatable, PoseStack poseStack, MultiBufferSource bufferSource, BakedGeoModel model,
                              VertexConsumer glowBuffer, float partialTick, int packedOverlay, int alpha) {
        getRenderer().reRender(model, poseStack, bufferSource, animatable, GLOW_TYPE, glowBuffer,
                partialTick, LightTexture.FULL_SKY, packedOverlay,
                GLOW_RED / 255.0F, GLOW_GREEN / 255.0F, GLOW_BLUE / 255.0F, alpha / 255.0F);
    }

    /**
     * 亮度包络：常态 {@link #IDLE_STRENGTH} → {@link Pekka#GLOW_RISE_TICKS} 爬升到
     * {@link #PEAK_STRENGTH} → 峰值维持 {@link Pekka#GLOW_HOLD_TICKS} → 余下时间回落到常态。
     * <p>
     * 返回值<b>不再夹上限</b>：可以大于 1，由 {@link #render} 拆成多趟叠加。
     */
    private static float getGlowStrength(Pekka animatable, float partialTick) {
        float strength = IDLE_STRENGTH;

        float remaining = animatable.getGlowTicks() - partialTick;
        if (remaining > 0) {
            float elapsed = Math.max(0.0F, Pekka.GLOW_DURATION - remaining);
            float holdEnd = Pekka.GLOW_RISE_TICKS + Pekka.GLOW_HOLD_TICKS;
            float envelope;
            if (elapsed < Pekka.GLOW_RISE_TICKS) {
                // 0 → 1：治疗后 10 tick 爬到峰值
                envelope = smoothstep(elapsed / Pekka.GLOW_RISE_TICKS);
            } else if (elapsed < holdEnd) {
                // 1：峰值再维持 10 tick
                envelope = 1.0F;
            } else {
                // 1 → 0：最后 20 tick 缓慢回落
                float fallTicks = Pekka.GLOW_DURATION - holdEnd;
                envelope = smoothstep(Math.max(0.0F, 1.0F - (elapsed - holdEnd) / fallTicks));
            }
            strength += (PEAK_STRENGTH - IDLE_STRENGTH) * envelope;
        }

        // 常态微光也带一点极缓的呼吸，避免看着像贴死的一层
        strength *= 0.8F + 0.2F * (float) Math.sin((animatable.tickCount + partialTick) * 0.157D);
        return Math.max(0.0F, strength);
    }

    private static float smoothstep(float t) {
        float clamped = Math.min(1.0F, Math.max(0.0F, t));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private static void applyVisibility(GeoBone bone, boolean ancestorIsGlow) {
        boolean glow = ancestorIsGlow || bone.getName().contains(GLOW_MARKER);

        if (glow) {
            bone.setHidden(false);          // 自身（或后代）需要渲染，同时放行子树
        } else {
            bone.setHidden(true);           // 不画自己的方块
            bone.setChildrenHidden(false);  // 但子树仍需继续遍历（否则 renderChildBones 会整棵跳过）
        }

        for (GeoBone child : bone.getChildBones()) {
            applyVisibility(child, glow);
        }
    }

    private static void restoreVisibility(GeoBone bone) {
        bone.setHidden(false);  // 同时把 hidden / childrenHidden 都复位
        for (GeoBone child : bone.getChildBones()) {
            restoreVisibility(child);
        }
    }
}
