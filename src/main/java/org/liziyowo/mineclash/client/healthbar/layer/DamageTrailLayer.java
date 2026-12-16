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
 * 掉血拖尾：在主填充右侧绘制缓慢消退的残血段，护盾条同理。
 */
public final class DamageTrailLayer implements HealthBarLayer {
    private static final float MIN_TRAIL = 0.002F;
    private static final int HP_TRAIL_COLOR = 0xC8FFF0D8;
    private static final int SHIELD_TRAIL_COLOR = 0xC8D8ECFF;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars()) {
            return;
        }
        HealthBarStyle style = context.style();
        ShieldBarStyle shieldStyle = context.shieldStyle();

        float healthTrail = layout.healthTrail();
        float healthRatio = layout.healthRatio();
        if (healthTrail > healthRatio + MIN_TRAIL) {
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
                    innerX + innerWidth * healthRatio,
                    innerY,
                    innerWidth * (healthTrail - healthRatio),
                    innerHeight,
                    0.0F, 0.0F, 1.0F, 1.0F,
                    HP_TRAIL_COLOR);
        }

        if (layout.hasShield()) {
            float shieldTrail = layout.shieldTrail();
            float shieldRatio = layout.shieldRatio();
            if (shieldTrail > shieldRatio + MIN_TRAIL) {
                float inset = shieldStyle.fillInset();
                float innerX = layout.barLeft() + inset;
                float innerY = layout.shieldTop() + inset;
                float innerWidth = layout.barWidth() - inset * 2.0F;
                float innerHeight = shieldStyle.height() - inset * 2.0F;
                VertexConsumer consumer = context.buffer().getBuffer(
                        MineClashRenderTypes.healthBar(shieldStyle.fillTexture()));
                HealthBarDraw.quad(consumer, context.matrix(),
                        innerX + innerWidth * shieldRatio,
                        innerY,
                        innerWidth * (shieldTrail - shieldRatio),
                        innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F,
                        SHIELD_TRAIL_COLOR);
            }
        }
    }
}
