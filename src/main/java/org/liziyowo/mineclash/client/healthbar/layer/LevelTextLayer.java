package org.liziyowo.mineclash.client.healthbar.layer;

import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.McFontGlyphs;

/**
 * 等级数字：使用原版 MC 字体，在底图与装饰层之上绘制。
 */
public final class LevelTextLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        if (context.layout().arenaBadge() || !CRConfig.ENABLE_LEVEL_BADGE.get()) {
            return;
        }
        HealthBarLayout layout = context.layout();
        if (layout.level() <= 1 && !CRConfig.ALWAYS_RENDER_LEVEL.get()) {
            return;
        }
        HealthBarBadgeStyle badge = context.badgeStyle();
        BadgeGeometry.Box box = BadgeGeometry.compute(context);
        McFontGlyphs.draw(
                context.buffer(),
                context.matrix(),
                box.label(),
                box.textX(),
                box.textY(),
                badge.textColor(),
                true,
                badge.textShadow()
        );
    }
}
