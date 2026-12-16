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
 * 主血条受击白色闪光。
 */
public final class HealthHitFlashLayer implements HealthBarLayer {
    private static final float MAX_ALPHA = 160.0F;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.hitFlash() <= 0.0F) {
            return;
        }
        int alpha = (int) (Math.min(1.0F, layout.hitFlash()) * MAX_ALPHA);
        if (alpha <= 0) {
            return;
        }
        int color = (alpha << 24) | 0xFFFFFF;
        HealthBarStyle style = context.style();
        ShieldBarStyle shieldStyle = context.shieldStyle();
        boolean asShield = style.showAsShield();
        float inset = asShield ? shieldStyle.fillInset() : style.fillInset();
        float barHeight = asShield ? shieldStyle.height() : style.barHeight();
        float innerX = layout.barLeft() + inset;
        float innerY = layout.hpTop() + inset;
        float innerWidth = layout.barWidth() - inset * 2.0F;
        float innerHeight = barHeight - inset * 2.0F;
        ResourceLocation texture = asShield ? shieldStyle.fillTexture() : style.fillTexture();
        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.quad(consumer, context.matrix(),
                innerX, innerY, innerWidth * layout.healthRatio(), innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F, color);
    }
}
