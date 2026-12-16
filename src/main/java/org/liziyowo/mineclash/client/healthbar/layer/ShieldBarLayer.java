package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 护盾条：位于主血条上方的小血条，外观与几何由 {@link ShieldBarStyle} 定义。
 */
public final class ShieldBarLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || !layout.hasShield()) {
            return;
        }
        ShieldBarStyle style = context.shieldStyle();
        VertexConsumer track = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.trackTexture()));
        HealthBarDraw.nineSlice(track, context.matrix(),
                layout.barLeft(), layout.shieldTop(), layout.barWidth(), style.height(),
                style.slice(), 0xFFFFFFFF);

        if (layout.shieldRatio() <= 0.0F) {
            return;
        }
        float innerX = layout.barLeft() + style.fillInset();
        float innerY = layout.shieldTop() + style.fillInset();
        float innerWidth = layout.barWidth() - style.fillInset() * 2.0F;
        float innerHeight = style.height() - style.fillInset() * 2.0F;
        float fillWidth = innerWidth * layout.shieldRatio();
        VertexConsumer fill = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.fillTexture()));
        HealthBarDraw.quad(fill, context.matrix(),
                innerX, innerY, fillWidth, innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F,
                layout.shieldColor());
    }
}
