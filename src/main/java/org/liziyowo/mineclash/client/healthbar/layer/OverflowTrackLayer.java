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
 * 溢出条外框：接在主血条右侧，而不是另起一行。
 */
public final class OverflowTrackLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        if (!layout.showBars() || layout.overflowTrackWidth() <= 0.0F) {
            return;
        }
        HealthBarStyle style = context.style();
        ShieldBarStyle shieldStyle = context.shieldStyle();
        boolean asShield = style.showAsShield();
        ResourceLocation texture = asShield ? shieldStyle.trackTexture() : style.trackTexture();
        float height = asShield ? shieldStyle.height() : style.barHeight();
        HealthBarStyle.Slice slice = asShield ? shieldStyle.slice() : style.barSlice();
        float left = layout.barLeft() + layout.barWidth();
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(texture));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                left, layout.hpTop(), layout.overflowTrackWidth(), height,
                slice, 0xFFFFFFFF);
    }
}
