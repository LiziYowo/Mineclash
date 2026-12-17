package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * 给 HUD 图层的顶点颜色统一乘上透明度，用于整块血条/等级牌的淡入淡出。
 */
public final class HealthBarAlphaBuffer implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final float alpha;

    public HealthBarAlphaBuffer(MultiBufferSource delegate, float alpha) {
        this.delegate = delegate;
        this.alpha = Math.max(0.0F, Math.min(1.0F, alpha));
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        VertexConsumer consumer = delegate.getBuffer(type);
        if (alpha >= 0.999F) {
            return consumer;
        }
        return new AlphaVertexConsumer(consumer, alpha);
    }

    private static final class AlphaVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final float alpha;

        AlphaVertexConsumer(VertexConsumer delegate, float alpha) {
            this.delegate = delegate;
            this.alpha = alpha;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            int scaledAlpha = Math.max(0, Math.min(255, Math.round(alpha * this.alpha)));
            delegate.setColor(red, green, blue, scaledAlpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            delegate.setNormal(x, y, z);
            return this;
        }
    }
}
