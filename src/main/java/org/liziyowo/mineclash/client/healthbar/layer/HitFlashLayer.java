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
 * 受击闪烁：在生命填充与护盾填充上叠一层短暂白色高光。
 */
public final class HitFlashLayer implements HealthBarLayer {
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
        ResourceLocation hpTexture = asShield ? shieldStyle.fillTexture() : style.fillTexture();
        VertexConsumer hpConsumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(hpTexture));
        HealthBarDraw.quad(hpConsumer, context.matrix(),
                innerX, innerY, innerWidth * layout.healthRatio(), innerHeight,
                0.0F, 0.0F, 1.0F, 1.0F, color);

        if (layout.hasShield() && layout.shieldRatio() > 0.0F) {
            float shieldInset = shieldStyle.fillInset();
            float shieldX = layout.barLeft() + shieldInset;
            float shieldY = layout.shieldTop() + shieldInset;
            float shieldWidth = layout.barWidth() - shieldInset * 2.0F;
            float shieldHeight = shieldStyle.height() - shieldInset * 2.0F;
            VertexConsumer shieldConsumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(shieldStyle.fillTexture()));
            HealthBarDraw.quad(shieldConsumer, context.matrix(),
                    shieldX, shieldY, shieldWidth * layout.shieldRatio(), shieldHeight,
                    0.0F, 0.0F, 1.0F, 1.0F, color);
        }
    }
}
