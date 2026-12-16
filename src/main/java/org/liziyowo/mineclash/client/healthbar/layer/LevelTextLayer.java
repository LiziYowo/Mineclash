package org.liziyowo.mineclash.client.healthbar.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;

/**
 * 等级数字：使用原版 MC 字体，在底图与装饰层之上绘制。
 */
public final class LevelTextLayer implements HealthBarLayer {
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
        Minecraft.getInstance().font.drawInBatch(
                Component.literal(Integer.toString(layout.level())).withStyle(ChatFormatting.BOLD),
                box.textX(),
                box.textY(),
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
