package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarSprites;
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
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                layout.barLeft(), layout.shieldTop(), layout.barWidth(), style.height(),
                style.track(), style.slice(), 0xFFFFFFFF);

        if (layout.shieldRatio() <= 0.0F) {
            return;
        }
        float inset = style.fillInset();
        float innerX = layout.barLeft() + inset;
        float innerY = layout.shieldTop() + inset;
        float innerWidth = layout.barWidth() - inset * 2.0F;
        float innerHeight = style.height() - inset * 2.0F;
        float fillWidth = innerWidth * layout.shieldRatio();
        HealthBarDraw.quadSprite(consumer, context.matrix(),
                innerX, innerY, fillWidth, innerHeight,
                style.fill(), layout.shieldColor());
    }
}
