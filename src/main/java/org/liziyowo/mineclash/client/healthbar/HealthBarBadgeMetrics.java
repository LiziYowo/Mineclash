package org.liziyowo.mineclash.client.healthbar;

/**
 * 等级牌尺寸计算，供血条展开锚点与等级牌本身共用。
 */
public final class HealthBarBadgeMetrics {
    private HealthBarBadgeMetrics() {
    }

    public static float textWidth(int level) {
        return McFontGlyphs.width(Integer.toString(level), true);
    }

    public static float badgeWidth(int level, HealthBarBadgeStyle badge) {
        if (HealthBarStyleManager.arena(badge)) return badge.minWidth();
        return Math.max(badge.minWidth(), textWidth(level) + badge.paddingX() * 2.0F);
    }
}
