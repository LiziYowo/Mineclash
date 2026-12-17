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
 * 血条底槽：圆角外框、内阴影与深色底。
 */
public final class BarTrackLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars()) {
            return;
        }
        HealthBarStyle style = context.style();
        boolean asShield = style.showAsShield();
        ShieldBarStyle shieldStyle = context.shieldStyle();
        ResourceLocation texture = asShield ? shieldStyle.trackTexture() : style.trackTexture();
        float barHeight = asShield ? shieldStyle.height() : style.barHeight();
        HealthBarStyle.Slice slice = asShield ? shieldStyle.slice() : style.barSlice();
        float trackWidth = layout.barWidth()
                + (layout.hasOverflowExtension() ? layout.overflowTrackWidth() : 0.0F);
        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                layout.barLeft(), layout.hpTop(), trackWidth, barHeight,
                slice, 0xFFFFFFFF);
    }
}
