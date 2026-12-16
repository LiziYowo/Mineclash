package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * 图集数字渲染：代替原版 Font 管线，使 HUD 可以全部放到世界渲染完成后的阶段。
 */
public final class HealthBarDigits {
    public static final float GLYPH_WIDTH = 7.0F;
    public static final float HEIGHT = 9.0F;
    private static final int CELL_WIDTH = 7;
    private static final int SHADOW_COLOR = 0xA0000000;

    private HealthBarDigits() {
    }

    public static float widthOf(int value) {
        return digitCount(Math.max(0, value)) * GLYPH_WIDTH;
    }

    public static void draw(VertexConsumer consumer, Matrix4f matrix, int value,
                            float x, float y, int color, boolean shadow) {
        String text = Integer.toString(Math.max(0, value));
        if (shadow) {
            drawString(consumer, matrix, text, x + 1.0F, y + 1.0F, SHADOW_COLOR);
        }
        drawString(consumer, matrix, text, x, y, color);
    }

    private static void drawString(VertexConsumer consumer, Matrix4f matrix, String text,
                                   float x, float y, int color) {
        HealthBarSprites.Sprite sprite = HealthBarSprites.DIGITS;
        for (int i = 0; i < text.length(); i++) {
            int digit = text.charAt(i) - '0';
            if (digit < 0 || digit > 9) {
                continue;
            }
            float pixelX = sprite.x() + digit * CELL_WIDTH;
            float u0 = pixelX / (float) HealthBarSprites.ATLAS_WIDTH;
            float u1 = (pixelX + CELL_WIDTH) / (float) HealthBarSprites.ATLAS_WIDTH;
            HealthBarDraw.quad(consumer, matrix,
                    x + i * GLYPH_WIDTH, y, GLYPH_WIDTH, HEIGHT,
                    u0, sprite.v0(), u1, sprite.v1(), color);
        }
    }

    private static int digitCount(int value) {
        int count = 1;
        while (value >= 10) {
            value /= 10;
            count++;
        }
        return count;
    }
}
