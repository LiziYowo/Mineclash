package org.liziyowo.mineclash.client.healthbar.layer;

import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeMetrics;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import net.minecraft.util.Mth;

/**
 * 等级牌布局计算，供底图、装饰层与文字层共用。
 */
final class BadgeGeometry {
    /** 原版 MC 字体的行高。 */
    static final float FONT_LINE_HEIGHT = 9.0F;

    private BadgeGeometry() {
    }

    /**
     * @param top          整体顶部（含上方皇冠）
     * @param height       整体高度（含上方皇冠）
     * @param bodyTop      底图主体顶部
     * @param bodyHeight   底图主体高度
     * @param topHeight    上方皇冠等装饰的高度
     */
    record Box(float left, float top, float width, float height,
               float bodyTop, float bodyHeight, float textX, float textY, float topHeight) {
    }

    static Box compute(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        HealthBarBadgeStyle badge = context.badgeStyle();
        float textWidth = HealthBarBadgeMetrics.textWidth(layout.level());
        float paddingX = badge.paddingX();
        float paddingY = badge.paddingY();
        float badgeWidth = HealthBarBadgeMetrics.badgeWidth(layout.level(), badge);
        float bodyHeight = FONT_LINE_HEIGHT + paddingY * 2.0F;
        float topHeight = badge.topTexture() != null ? badge.topHeight() : 0.0F;
        float totalHeight = bodyHeight + topHeight;
        float badgeRight = layout.showBars()
                ? layout.barLeft() - badge.gap()
                : badgeWidth / 2.0F;
        // 主体（底图与等级数字）与血条/护盾条竖直居中，皇冠再叠在主体上方。
        // 血条出现/收起时，等级牌在“居中”和“贴靠血条”之间跟随血条展开进度移动。
        float attachedBodyTop = -layout.componentHeight() / 2.0F - bodyHeight / 2.0F;
        float centeredBodyTop = -bodyHeight / 2.0F;
        float bodyTop = Mth.lerp(layout.reveal(), centeredBodyTop, attachedBodyTop);
        // 王冠底部略微压进牌体，避免顶部透明边缘与牌体之间出现缝隙。
        float topTrimOverlap = Math.min(1.5F, topHeight * 0.5F);
        float top = bodyTop - topHeight + topTrimOverlap;
        float badgeLeft = badgeRight - badgeWidth;
        float textX = badgeLeft + (badgeWidth - textWidth) / 2.0F;
        float textY = bodyTop + paddingY;
        return new Box(badgeLeft, top, badgeWidth, totalHeight - topTrimOverlap,
                bodyTop, bodyHeight, textX, textY, topHeight);
    }
}
