package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarSprites;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 进化单位等级牌左侧的紫色标记，紫晶贴图由样式提供。
 */
public final class EvolutionMarkerLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        if (!CRConfig.ENABLE_LEVEL_BADGE.get()) {
            return;
        }
        HealthBarLayout layout = context.layout();
        if (!layout.evolved()) {
            return;
        }
        if (layout.level() <= 1 && !CRConfig.ALWAYS_RENDER_LEVEL.get()) {
            return;
        }
        BadgeGeometry.Box badge = BadgeGeometry.compute(context);
        HealthBarStyle.EvolutionMarkerStyle marker = context.style().evolutionMarker();
        float markerX = badge.left() + marker.offsetX();
        float markerY = badge.top() + (badge.height() - marker.height()) / 2.0F + marker.offsetY();
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        HealthBarDraw.quadSprite(consumer, context.matrix(),
                markerX, markerY, marker.width(), marker.height(),
                marker.sprite(), 0xFFFFFFFF);
    }
}
