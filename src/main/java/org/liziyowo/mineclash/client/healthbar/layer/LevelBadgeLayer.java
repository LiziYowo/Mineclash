package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import org.liziyowo.mineclash.CRConfig;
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

    @Override
    public void render(HealthBarContext context) {
        if (!CRConfig.ENABLE_LEVEL_BADGE.get()) {
            return;
        }
        HealthBarLayout layout = context.layout();
        HealthBarStyle style = context.style();
        if (layout.level() <= 1 && !CRConfig.ALWAYS_RENDER_LEVEL.get()) {
            return;
        }
        HealthBarStyle.BadgeStyle badge = style.badge();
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

        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(badge.texture()));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                badgeLeft, badgeTop, badgeWidth, badgeHeight,
                badge.slice(), layout.badgeColor());

        font.drawInBatch(
                text,
                badgeLeft + (badgeWidth - textWidth) / 2.0F,
                badgeTop + padding,
                badge.textColor(),
                badge.textShadow(),
                context.matrix(),
                context.buffer(),
                Font.DisplayMode.SEE_THROUGH,
                0x000000,
                LightTexture.FULL_BRIGHT
        );
    }
}
