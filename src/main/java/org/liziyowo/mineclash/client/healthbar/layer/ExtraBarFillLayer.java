package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 所有附加生命层的前景填充。
 */
public final class ExtraBarFillLayer implements HealthBarLayer {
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
            if (bar.ratio() <= 0.0F) {
                continue;
            }
            HealthBarDraw.quad(consumer, context.matrix(),
                    innerX, bar.top() + inset, innerWidth * bar.ratio(), innerHeight,
                    0.0F, 0.0F, 1.0F, 1.0F, bar.color());
        }
    }
}
