package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 附加生命层的掉层拖尾。
 */
public final class ExtraBarDamageTrailLayer implements HealthBarLayer {
    private static final float MIN_TRAIL = 0.002F;
    private static final int TRAIL_COLOR = 0xC8D8ECFF;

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
            if (bar.trail() <= bar.ratio() + MIN_TRAIL) {
                continue;
            }
            HealthBarDraw.quad(consumer, context.matrix(),
                    innerX + innerWidth * bar.ratio(), bar.top() + inset,
                    innerWidth * (bar.trail() - bar.ratio()), innerHeight,
                    0.0F, 0.0F, 1.0F, 1.0F, TRAIL_COLOR);
        }
    }
}
