package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDigits;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarSprites;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 等级牌：圆角贴图徽记 + 图集数字。与血条共用 {@link HealthBarLayout}。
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
        HealthBarStyle.BadgeStyle badge = context.style().badge();
        BadgeGeometry.Box box = BadgeGeometry.compute(context);

        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                box.left(), box.top(), box.width(), box.height(),
                badge.sprite(), badge.slice(), layout.badgeColor());
        HealthBarDigits.draw(consumer, context.matrix(), layout.level(),
                box.textX(), box.textY(), badge.textColor(), badge.textShadow());
    }
}
