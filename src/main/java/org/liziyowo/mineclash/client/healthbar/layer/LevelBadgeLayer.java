package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 等级牌：圆角贴图徽记 + 原版加粗数字。与血条共用 {@link HealthBarLayout}。
 */
public final class LevelBadgeLayer implements HealthBarLayer {
    private static final float FONT_LINE_HEIGHT = 9.0F;
    private static final int LEVEL_TEXT_COLOR = 0xFFFFFFFF;

    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        HealthBarStyle style = context.style();
        Font font = Minecraft.getInstance().font;

        Component text = Component.literal(String.valueOf(layout.level())).withStyle(ChatFormatting.BOLD);
        int textWidth = font.width(text);
        float badgeWidth = textWidth + style.badgePadding() * 2.0F;
        float badgeHeight = FONT_LINE_HEIGHT + style.badgePadding() * 2.0F;

        float badgeRight = layout.showBars()
                ? layout.barLeft() - style.badgeGap()
                : badgeWidth / 2.0F;
        float badgeTop = layout.showBars()
                ? -layout.componentHeight() / 2.0F - badgeHeight / 2.0F
                : -badgeHeight / 2.0F;
        float badgeLeft = badgeRight - badgeWidth;

        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(style.badgeTexture()));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                badgeLeft, badgeTop, badgeWidth, badgeHeight,
                style.badgeSlice(), layout.badgeColor());

        font.drawInBatch(
                text,
                badgeLeft + style.badgePadding(),
                badgeTop + style.badgePadding(),
                LEVEL_TEXT_COLOR,
                true,
                context.matrix(),
                context.buffer(),
                Font.DisplayMode.SEE_THROUGH,
                0x000000,
                LightTexture.FULL_BRIGHT
        );
    }
}
