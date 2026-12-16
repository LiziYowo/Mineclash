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
 * 主血条掉血拖尾。
 */
public final class HealthDamageTrailLayer implements HealthBarLayer {
    private static final float MIN_TRAIL = 0.002F;
    private static final int TRAIL_COLOR = 0xC8FFF0D8;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars()) {
            return;
        }
        float healthTrail = layout.healthTrail();
        float healthRatio = layout.healthRatio();
        if (healthTrail <= healthRatio + MIN_TRAIL) {
            return;
        }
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
                innerX + innerWidth * healthRatio, innerY,
                innerWidth * (healthTrail - healthRatio), innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F, TRAIL_COLOR);
    }
}
