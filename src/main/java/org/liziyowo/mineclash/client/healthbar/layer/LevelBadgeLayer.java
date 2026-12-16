package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 等级牌底图：按 badge 样式染色后绘制，叠加在血条左侧并与之相连。
 */
public final class LevelBadgeLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        if (!CRConfig.ENABLE_LEVEL_BADGE.get()) {
            return;
        }
        HealthBarLayout layout = context.layout();
        if (layout.level() <= 1 && !CRConfig.ALWAYS_RENDER_LEVEL.get()) {
            return;
        }
        HealthBarBadgeStyle badge = context.badgeStyle();
        BadgeGeometry.Box box = BadgeGeometry.compute(context);
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(badge.texture()));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                box.left(), box.bodyTop(), box.width(), box.bodyHeight(),
                badge.slice(), layout.badgeColor());
    }
}
