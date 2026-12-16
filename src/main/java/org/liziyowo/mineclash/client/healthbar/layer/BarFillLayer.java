package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 血条前景填充：从左往右按血量比例绘制。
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
        ResourceLocation texture = asShield ? shieldStyle.fillTexture() : style.fillTexture();
        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.quad(consumer, context.matrix(),
                innerX, innerY, fillWidth, innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F, layout.hpColor());
    }
}
