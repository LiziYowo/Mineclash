package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 血条前景填充：从左侧裁切，队伍色/血量渐变色由布局统一给出。
 */
public final class BarFillLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.healthRatio() <= 0.0F) {
            return;
        }
        HealthBarStyle style = context.style();
        float innerX = layout.barLeft() + style.fillInset();
        float innerY = layout.hpTop() + style.fillInset();
        float innerWidth = layout.barWidth() - style.fillInset() * 2.0F;
        float innerHeight = style.barHeight() - style.fillInset() * 2.0F;
        float fillWidth = innerWidth * layout.healthRatio();
        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.fillTexture()));
        HealthBarDraw.quad(consumer, context.matrix(),
                innerX, innerY, fillWidth, innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F,
                layout.hpColor());
    }
}
