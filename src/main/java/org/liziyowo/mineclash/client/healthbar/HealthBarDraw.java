package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * 血条使用的带贴图四边形绘制工具。
 */
public final class HealthBarDraw {
    private HealthBarDraw() {
    }

    public static void quad(
            VertexConsumer consumer,
            Matrix4f matrix,
            float x,
            float y,
            float width,
            float height,
            float u0,
            float v0,
            float u1,
            float v1,
            int color
    ) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        float alpha = (color >> 24 & 255) / 255.0F;
        float red = (color >> 16 & 255) / 255.0F;
        float green = (color >> 8 & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;

        consumer.addVertex(matrix, x, y + height, 0.0F)
                .setUv(u0, v1)
                .setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, x + width, y + height, 0.0F)
                .setUv(u1, v1)
                .setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, x + width, y, 0.0F)
                .setUv(u1, v0)
                .setColor(red, green, blue, alpha);
        consumer.addVertex(matrix, x, y, 0.0F)
                .setUv(u0, v0)
                .setColor(red, green, blue, alpha);
    }

    public static void nineSlice(
            VertexConsumer consumer,
            Matrix4f matrix,
            float x,
            float y,
            float width,
            float height,
            HealthBarSprites.Sprite sprite,
            HealthBarStyle.Slice slice,
            int color
    ) {
        float left = Math.min(slice.left(), width * 0.5F);
        float right = Math.min(slice.right(), width * 0.5F);
        float top = Math.min(slice.top(), height * 0.5F);
        float bottom = Math.min(slice.bottom(), height * 0.5F);

        float uSpan = sprite.u1() - sprite.u0();
        float vSpan = sprite.v1() - sprite.v0();
        float uLeft = sprite.u0() + uSpan * (slice.left() / slice.textureWidth());
        float uRight = sprite.u1() - uSpan * (slice.right() / slice.textureWidth());
        float vTop = sprite.v0() + vSpan * (slice.top() / slice.textureHeight());
        float vBottom = sprite.v1() - vSpan * (slice.bottom() / slice.textureHeight());

        float[] xs = {x, x + left, x + width - right, x + width};
        float[] us = {sprite.u0(), uLeft, uRight, sprite.u1()};
        float[] ys = {y, y + top, y + height - bottom, y + height};
        float[] vs = {sprite.v0(), vTop, vBottom, sprite.v1()};

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                float quadWidth = xs[col + 1] - xs[col];
                float quadHeight = ys[row + 1] - ys[row];
                if (quadWidth <= 0.0F || quadHeight <= 0.0F) {
                    continue;
                }
                quad(consumer, matrix, xs[col], ys[row], quadWidth, quadHeight,
                        us[col], vs[row], us[col + 1], vs[row + 1], color);
            }
        }
    }

    public static void quadSprite(
            VertexConsumer consumer,
            Matrix4f matrix,
            float x,
            float y,
            float width,
            float height,
            HealthBarSprites.Sprite sprite,
            int color
    ) {
        quad(consumer, matrix, x, y, width, height,
                sprite.u0(), sprite.v0(), sprite.u1(), sprite.v1(), color);
    }
}
