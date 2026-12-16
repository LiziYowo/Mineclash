package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarSprites;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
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
        ShieldBarStyle shieldStyle = context.shieldStyle();
        boolean asShield = style.showAsShield();
        float fillInset = asShield ? shieldStyle.fillInset() : style.fillInset();
        float barHeight = asShield ? shieldStyle.height() : style.barHeight();
        float innerX = layout.barLeft() + fillInset;
        float innerY = layout.hpTop() + fillInset;
        float innerWidth = layout.barWidth() - fillInset * 2.0F;
        float innerHeight = barHeight - fillInset * 2.0F;
        float fillWidth = innerWidth * layout.healthRatio();
        HealthBarSprites.Sprite fill = asShield ? shieldStyle.fill() : style.fill();
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        HealthBarDraw.quadSprite(consumer, context.matrix(),
                innerX, innerY, fillWidth, innerHeight,
                fill, layout.hpColor());
    }
}
