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
 * 护盾破裂闪光：短暂放大并淡出的护盾条高亮。
 */
public final class ShieldBreakLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || !layout.hasShield() || layout.shieldBreak() <= 0.0F) {
            return;
        }
        ShieldBarStyle style = context.shieldStyle();
        float flash = Math.min(1.0F, layout.shieldBreak());
        float expand = 2.0F * flash;
        float inset = style.fillInset();
        float innerX = layout.barLeft() + inset;
        float innerY = layout.shieldTop() + inset - expand;
        float innerWidth = layout.barWidth() - inset * 2.0F;
        float innerHeight = style.height() - inset * 2.0F + expand * 2.0F;
        int alpha = (int) (flash * 220.0F);
        if (alpha <= 0) {
            return;
        }
        int color = (alpha << 24) | 0xFFFFFF;
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        HealthBarDraw.quadSprite(consumer, context.matrix(),
                innerX, innerY, innerWidth, innerHeight,
                style.fill(), color);
    }
}
