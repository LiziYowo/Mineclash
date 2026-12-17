package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.BadgeBoostRenderer;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 额外升级（boosted）的金色外框。
 *
 * <p>不替换基础等级牌：在基础牌型（普通/英雄/觉醒/护盾等）之后，把该牌型对应的底图、装饰层
 * 和王冠的 alpha 轮廓略微向外重复绘制一圈金色剪影，再让正常牌体覆盖在上面。因此新增基础牌型
 * 不需要再单独制作 boosted 变体。</p>
 */
public final class BadgeBoostLayer implements HealthBarLayer {
    private static final int GOLD_COLOR = 0xFFEEB93A;
    /** 两圈偏移：靠内的偏移填满边框，最外圈决定金边宽度。 */
    private static final float[][] OUTLINE_OFFSETS = {
            {-1.0F, 0.0F}, {1.0F, 0.0F}, {0.0F, -1.0F}, {0.0F, 1.0F},
            {-0.7F, -0.7F}, {0.7F, -0.7F}, {-0.7F, 0.7F}, {0.7F, 0.7F},
            {-2.0F, 0.0F}, {2.0F, 0.0F}, {0.0F, -2.0F}, {0.0F, 2.0F},
            {-1.4F, -1.4F}, {1.4F, -1.4F}, {-1.4F, 1.4F}, {1.4F, 1.4F}
    };

    @Override
    public void render(HealthBarContext context) {
        if (!CRConfig.ENABLE_LEVEL_BADGE.get() || BadgeBoostRenderer.shader() == null) {
            return;
        }
        HealthBarLayout layout = context.layout();
        if (layout.level() <= 1 && !CRConfig.ALWAYS_RENDER_LEVEL.get()) {
            return;
        }
        if (!layout.boosted()) {
            return;
        }
        HealthBarBadgeStyle badge = context.badgeStyle();
        BadgeGeometry.Box box = BadgeGeometry.compute(context);

        for (float[] offset : OUTLINE_OFFSETS) {
            float left = box.left() + offset[0];
            float bodyTop = box.bodyTop() + offset[1];
            VertexConsumer base = context.buffer().getBuffer(
                    MineClashRenderTypes.badgeSilhouette(badge.texture()));
            HealthBarDraw.nineSlice(base, context.matrix(),
                    left, bodyTop, box.width(), box.bodyHeight(),
                    badge.slice(), GOLD_COLOR);

            if (badge.trimTexture() != null) {
                VertexConsumer trim = context.buffer().getBuffer(
                        MineClashRenderTypes.badgeSilhouette(badge.trimTexture()));
                HealthBarDraw.nineSlice(trim, context.matrix(),
                        left, bodyTop, box.width(), box.bodyHeight(),
                        badge.slice(), GOLD_COLOR);
            }
            if (badge.topTexture() != null && box.topHeight() > 0.0F) {
                VertexConsumer top = context.buffer().getBuffer(
                        MineClashRenderTypes.badgeSilhouette(badge.topTexture()));
                HealthBarDraw.quad(top, context.matrix(),
                        left, box.top() + offset[1], box.width(), box.topHeight(),
                        0.0F, 0.0F, 1.0F, 1.0F, GOLD_COLOR);
            }
        }
    }
}
