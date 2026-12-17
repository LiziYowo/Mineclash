package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 分段血条的分隔线：在填充条上按段数叠加竖直分隔贴图。
 */
public final class SegmentDividerLayer implements HealthBarLayer {
    private static final float DIVIDER_WIDTH = 2.0F;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        HealthBarStyle style = context.style();
        int segments = style.segments();
        if (!layout.showBars() || segments <= 1) {
            return;
        }

        boolean asShield = style.showAsShield();
        float fillInset = asShield ? context.shieldStyle().fillInset() : style.fillInset();
        float barHeight = asShield ? context.shieldStyle().height() : style.barHeight();
        float innerX = layout.barLeft() + fillInset;
        float innerY = layout.hpTop() + fillInset;
        float innerWidth = layout.mainFillWidth(fillInset);
        float innerHeight = barHeight - fillInset * 2.0F;
        if (innerWidth <= 0.0F) {
            return;
        }

        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(style.dividerTexture()));
        for (int i = 1; i < segments; i++) {
            float centerX = innerX + innerWidth * i / segments;
            HealthBarDraw.quad(consumer, context.matrix(),
                    centerX - DIVIDER_WIDTH / 2.0F, innerY, DIVIDER_WIDTH, innerHeight,
                    0.0F, 0.0F, 1.0F, 1.0F, 0xFFFFFFFF);
        }
    }
}
