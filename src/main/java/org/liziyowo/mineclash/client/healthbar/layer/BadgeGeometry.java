package org.liziyowo.mineclash.client.healthbar.layer;

import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyleManager;
import org.liziyowo.mineclash.client.healthbar.McFontGlyphs;

/**
 * 等级牌布局计算，供底图、装饰层与文字层共用。
 */
public final class BadgeGeometry {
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
    public record Box(float left, float top, float width, float height,
               float bodyTop, float bodyHeight, float textX, float textY, float topHeight, float gap, String label) {
    }

    static Box compute(HealthBarContext context) { return context.layout().badge(); }

    public static Box measure(HealthBarBadgeStyle badge, int level, boolean show, float width, float height) {
        String text = Integer.toString(level);
        if (HealthBarStyleManager.arena(badge)) {
            // 牌宽固定，数字位数只改变内侧字距。以血槽中线为轴，冠尖不挤压下方的数字。
            float w = badge.minWidth();
            float body = FONT_LINE_HEIGHT + 2 * badge.paddingY();
            float crown = badge.hero() ? badge.topHeight() : 0;
            float left = show ? -width * .5f - badge.gap() - w : -w * .5f;
            float top = -(body + (show ? height : 0)) * .5f;
            return new Box(left, top-crown, w, body+crown, top, body, left+w*.5f, top+body*.5f,
                    crown, badge.gap(), text);
        }
        float textWidth = McFontGlyphs.width(text, true);
        float paddingX = badge.paddingX();
        float paddingY = badge.paddingY();
        float badgeWidth = Math.max(badge.minWidth(), textWidth + paddingX * 2.0F);
        float bodyHeight = FONT_LINE_HEIGHT + paddingY * 2.0F;
        float topHeight = badge.topTexture() != null ? badge.topHeight() : 0.0F;
        float totalHeight = bodyHeight + topHeight;
        float badgeRight = show
                ? -width / 2 - badge.gap()
                : badgeWidth / 2.0F;
        // 主体（底图与等级数字）与血条/护盾条竖直居中，皇冠再叠在主体上方。
        float bodyTop = show
                ? -height / 2.0F - bodyHeight / 2.0F
                : -bodyHeight / 2.0F;
        // 王冠底部略微压进牌体，避免顶部透明边缘与牌体之间出现缝隙。
        float topTrimOverlap = Math.min(1.5F, topHeight * 0.5F);
        float top = bodyTop - topHeight + topTrimOverlap;
        float badgeLeft = badgeRight - badgeWidth;
        float textX = badgeLeft + (badgeWidth - textWidth) / 2.0F;
        float textY = bodyTop + paddingY;
        return new Box(badgeLeft, top, badgeWidth, totalHeight - topTrimOverlap,
                bodyTop, bodyHeight, textX, textY, topHeight, badge.gap(), text);
    }
}
