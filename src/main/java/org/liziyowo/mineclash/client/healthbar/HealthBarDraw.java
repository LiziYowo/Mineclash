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
        // 1.20.1 的 BufferVertexConsumer 只接受当前格式元素的调用。
        // POSITION_TEX_COLOR 的顺序是 Position -> UV0 -> Color，因此必须先写 UV 再写颜色。
        float alpha = (color >> 24 & 255) / 255.0F;
        float red = (color >> 16 & 255) / 255.0F;
        float green = (color >> 8 & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;

        consumer.vertex(matrix, x, y + height, 0.0F)
                .uv(u0, v1)
                .color(red, green, blue, alpha)
                .endVertex();
        consumer.vertex(matrix, x + width, y + height, 0.0F)
                .uv(u1, v1)
                .color(red, green, blue, alpha)
                .endVertex();
        consumer.vertex(matrix, x + width, y, 0.0F)
                .uv(u1, v0)
                .color(red, green, blue, alpha)
                .endVertex();
        consumer.vertex(matrix, x, y, 0.0F)
                .uv(u0, v0)
                .color(red, green, blue, alpha)
                .endVertex();
    }

    public static void nineSlice(
            VertexConsumer consumer,
            Matrix4f matrix,
            float x,
            float y,
            float width,
            float height,
            HealthBarStyle.Slice slice,
            int color
    ) {
        float left = Math.min(slice.left(), width * 0.5F);
        float right = Math.min(slice.right(), width * 0.5F);
        float top = Math.min(slice.top(), height * 0.5F);
        float bottom = Math.min(slice.bottom(), height * 0.5F);

        float uLeft = slice.left() / slice.textureWidth();
        float uRight = 1.0F - slice.right() / slice.textureWidth();
        float vTop = slice.top() / slice.textureHeight();
        float vBottom = 1.0F - slice.bottom() / slice.textureHeight();

        float[] xs = {x, x + left, x + width - right, x + width};
        float[] us = {0.0F, uLeft, uRight, 1.0F};
        float[] ys = {y, y + top, y + height - bottom, y + height};
        float[] vs = {0.0F, vTop, vBottom, 1.0F};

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
}
