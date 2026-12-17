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
 * 主血条与溢出血条之间的 1px 黑色分隔。
 */
public final class OverflowDividerLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || !layout.hasOverflowExtension()) {
            return;
        }
        HealthBarStyle style = context.style();
        ShieldBarStyle shieldStyle = context.shieldStyle();
        boolean asShield = style.showAsShield();
        ResourceLocation texture = asShield ? shieldStyle.fillTexture() : style.fillTexture();
        float height = asShield ? shieldStyle.height() : style.barHeight();
        float left = layout.barLeft() + layout.barWidth()
                - HealthBarLayout.OVERFLOW_DIVIDER_WIDTH * 0.5F;
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.quad(consumer, context.matrix(),
                left, layout.hpTop(),
                HealthBarLayout.OVERFLOW_DIVIDER_WIDTH, height,
                0.0F, 0.0F, 1.0F, 1.0F, 0xFF000000);
    }
}
