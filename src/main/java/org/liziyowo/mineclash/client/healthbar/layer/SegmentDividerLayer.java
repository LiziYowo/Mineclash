package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarSprites;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 分段血条的分隔线层：在填充条上按段数叠加竖直分隔贴图。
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
        float innerWidth = layout.barWidth() - fillInset * 2.0F;
        float innerHeight = barHeight - fillInset * 2.0F;

        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        for (int i = 1; i < segments; i++) {
            float centerX = innerX + innerWidth * i / segments;
            HealthBarDraw.quadSprite(consumer, context.matrix(),
                    centerX - DIVIDER_WIDTH / 2.0F, innerY, DIVIDER_WIDTH, innerHeight,
                    style.divider(), 0xFFFFFFFF);
        }
    }
}
