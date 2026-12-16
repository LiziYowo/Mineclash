package org.liziyowo.mineclash.client.healthbar.layer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;

/**
 * 等级牌的布局计算，供等级牌层与进化标记层共享，避免两处位置漂移。
 */
final class BadgeGeometry {
    static final float FONT_LINE_HEIGHT = 9.0F;

    private BadgeGeometry() {
    }

    record Box(float left, float top, float width, float height, float textX, float textY) {
    }

    static Box compute(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        HealthBarStyle.BadgeStyle badge = context.style().badge();
        Font font = Minecraft.getInstance().font;
        Component text = Component.literal(String.valueOf(layout.level())).withStyle(ChatFormatting.BOLD);
        int textWidth = font.width(text);
        float padding = badge.padding();
        float badgeWidth = Math.max(badge.minWidth(), textWidth + padding * 2.0F);
        float badgeHeight = FONT_LINE_HEIGHT + padding * 2.0F;
        float badgeRight = layout.showBars()
                ? layout.barLeft() - badge.gap()
                : badgeWidth / 2.0F;
        float badgeTop = layout.showBars()
                ? -layout.componentHeight() / 2.0F - badgeHeight / 2.0F
                : -badgeHeight / 2.0F;
        float badgeLeft = badgeRight - badgeWidth;
        float textX = badgeLeft + (badgeWidth - textWidth) / 2.0F;
        float textY = badgeTop + padding;
        return new Box(badgeLeft, badgeTop, badgeWidth, badgeHeight, textX, textY);
    }
}
