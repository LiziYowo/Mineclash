package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 护盾条受击白色闪光。
 */
public final class ShieldHitFlashLayer implements HealthBarLayer {
    private static final float MAX_ALPHA = 160.0F;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || !layout.hasShield() || layout.shieldRatio() <= 0.0F
                || layout.motion().shieldHit() <= 0.0F) {
            return;
        }
        int alpha = (int) (Math.min(1.0F, layout.motion().shieldHit()) * MAX_ALPHA);
        if (alpha <= 0) {
            return;
        }
        int color = (alpha << 24) | 0xFFFFFF;
        ShieldBarStyle style = context.shieldStyle();
        float inset = style.fillInset();
        float innerX = layout.barLeft() + inset;
        float innerY = layout.shieldTop() + inset;
        float innerWidth = layout.barWidth() - inset * 2.0F;
        float innerHeight = style.height() - inset * 2.0F;
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(style.fillTexture()));
        HealthBarDraw.quad(consumer, context.matrix(),
                innerX, innerY, innerWidth * layout.shieldRatio(), innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F, color);
    }
}
