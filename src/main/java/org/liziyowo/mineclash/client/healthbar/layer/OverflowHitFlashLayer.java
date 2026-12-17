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
 * 溢出条受击白色闪光。
 */
public final class OverflowHitFlashLayer implements HealthBarLayer {
    private static final float MAX_ALPHA = 160.0F;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.overflowFillWidth() <= 0.0F || layout.hitFlash() <= 0.0F) {
            return;
        }
        int alpha = (int) (Math.min(1.0F, layout.hitFlash()) * MAX_ALPHA);
        if (alpha <= 0) {
            return;
        }
        HealthBarStyle style = context.style();
        ShieldBarStyle shieldStyle = context.shieldStyle();
        boolean asShield = style.showAsShield();
        float inset = asShield ? shieldStyle.fillInset() : style.fillInset();
        float barHeight = asShield ? shieldStyle.height() : style.barHeight();
        float halfDivider = HealthBarLayout.OVERFLOW_DIVIDER_WIDTH * 0.5F;
        float innerWidth = layout.overflowFillWidth() - halfDivider - inset;
        if (innerWidth <= 0.0F) {
            return;
        }
        ResourceLocation texture = asShield ? shieldStyle.fillTexture() : style.fillTexture();
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.quad(consumer, context.matrix(),
                layout.barLeft() + layout.barWidth() + halfDivider,
                layout.hpTop() + inset,
                innerWidth,
                barHeight - inset * 2.0F,
                0.0F, 0.0F, 1.0F, 1.0F,
                (alpha << 24) | 0xFFFFFF);
    }
}
