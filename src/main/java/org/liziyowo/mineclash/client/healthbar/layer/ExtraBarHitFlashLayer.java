package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 附加生命层的受击白色闪光。
 */
public final class ExtraBarHitFlashLayer implements HealthBarLayer {
    private static final float MAX_ALPHA = 160.0F;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.layerBars().isEmpty()) {
            return;
        }
        ShieldBarStyle style = context.shieldStyle();
        float inset = style.fillInset();
        float innerX = layout.barLeft() + inset;
        float innerWidth = layout.barWidth() - inset * 2.0F;
        float innerHeight = style.height() - inset * 2.0F;
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(style.fillTexture()));
        for (HealthBarLayout.LayerBar bar : layout.layerBars()) {
            if (bar.ratio() <= 0.0F || bar.hitFlash() <= 0.0F) {
                continue;
            }
            int alpha = (int) (Math.min(1.0F, bar.hitFlash()) * MAX_ALPHA);
            if (alpha <= 0) {
                continue;
            }
            int color = (alpha << 24) | 0xFFFFFF;
            HealthBarDraw.quad(consumer, context.matrix(),
                    innerX, bar.top() + inset, innerWidth * bar.ratio(), innerHeight,
                    0.0F, 0.0F, 1.0F, 1.0F, color);
        }
    }
}
