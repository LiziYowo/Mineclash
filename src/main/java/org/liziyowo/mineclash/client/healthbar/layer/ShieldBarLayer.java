package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 护盾条：位于主血条上方的小血条，暂时复用主血条贴图。
 */
public final class ShieldBarLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || !layout.hasShield() || layout.shieldRatio() <= 0.0F) {
            return;
        }
        HealthBarStyle style = context.style();
        VertexConsumer track = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.trackTexture()));
        HealthBarDraw.nineSlice(track, context.matrix(),
                layout.barLeft(), layout.shieldTop(), layout.barWidth(), style.shieldHeight(),
                style.barSlice(), 0xFFFFFFFF);

        float innerX = layout.barLeft() + style.fillInset();
        float innerY = layout.shieldTop() + style.fillInset();
        float innerWidth = layout.barWidth() - style.fillInset() * 2.0F;
        float innerHeight = style.shieldHeight() - style.fillInset() * 2.0F;
        float fillWidth = innerWidth * layout.shieldRatio();
        VertexConsumer fill = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.fillTexture()));
        HealthBarDraw.quad(fill, context.matrix(),
                innerX, innerY, fillWidth, innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F,
                layout.shieldColor());
    }
}
