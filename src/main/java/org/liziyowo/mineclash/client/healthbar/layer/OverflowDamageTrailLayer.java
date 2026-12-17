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
 * 溢出条掉血拖尾。
 */
public final class OverflowDamageTrailLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.overflowTrackWidth() <= 0.0F) {
            return;
        }
        HealthBarStyle style = context.style();
        ShieldBarStyle shieldStyle = context.shieldStyle();
        boolean asShield = style.showAsShield();
        float inset = asShield ? shieldStyle.fillInset() : style.fillInset();
        float barHeight = asShield ? shieldStyle.height() : style.barHeight();
        float halfDivider = HealthBarLayout.OVERFLOW_DIVIDER_WIDTH * 0.5F;
        float left = layout.barLeft() + layout.barWidth() + halfDivider;
        float right = layout.barLeft() + layout.barWidth() + layout.overflowTrackWidth() - inset;
        float innerFillWidth = layout.overflowFillWidth() > 0.0F
                ? Math.max(0.0F, layout.overflowFillWidth() - halfDivider - inset)
                : 0.0F;
        float trailStart = left + innerFillWidth;
        float trailWidth = right - trailStart;
        if (trailWidth <= 0.0F) {
            return;
        }
        ResourceLocation texture = asShield ? shieldStyle.fillTexture() : style.fillTexture();
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.quad(consumer, context.matrix(),
                trailStart,
                layout.hpTop() + inset,
                trailWidth,
                barHeight - inset * 2.0F,
                0.0F, 0.0F, 1.0F, 1.0F,
                layout.overflowTrailColor());
    }
}
