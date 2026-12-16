package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 血条底槽（圆角外框、内阴影与深色底）。
 */
public final class BarTrackLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars()) {
            return;
        }
        HealthBarStyle style = context.style();
        if (style.showAsShield()) {
            ShieldBarStyle shieldStyle = context.shieldStyle();
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(shieldStyle.trackTexture()));
            HealthBarDraw.nineSlice(consumer, context.matrix(),
                    layout.barLeft(), layout.hpTop(), layout.barWidth(), shieldStyle.height(),
                    shieldStyle.slice(), 0xFFFFFFFF);
            return;
        }
        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.trackTexture()));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                layout.barLeft(), layout.hpTop(), layout.barWidth(), style.barHeight(),
                style.barSlice(), 0xFFFFFFFF);
    }
}
