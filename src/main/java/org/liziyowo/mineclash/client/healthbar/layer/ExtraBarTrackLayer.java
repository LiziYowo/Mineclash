package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 所有附加生命层（护盾、过量生命等）的底槽。
 */
public final class ExtraBarTrackLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.layerBars().isEmpty()) {
            return;
        }
        ShieldBarStyle style = context.shieldStyle();
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(style.trackTexture()));
        for (HealthBarLayout.LayerBar bar : layout.layerBars()) {
            HealthBarDraw.nineSlice(consumer, context.matrix(),
                    layout.barLeft(), bar.top(), layout.barWidth(), style.height(),
                    style.slice(), 0xFFFFFFFF);
        }
    }
}
