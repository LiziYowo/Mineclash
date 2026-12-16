package org.liziyowo.mineclash.client.healthbar.layer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;

/**
 * 血条上方的生命值数字，当前仅塔样式启用。
 */
public final class HealthNumberLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        HealthBarLayout layout = context.layout();
        HealthBarStyle.HealthNumberStyle number = context.style().healthNumber();
        if (!number.show() || !layout.showBars()) {
            return;
        }
        int health = Math.max(0, Mth.ceil(context.entity().getHealth()));
        Minecraft.getInstance().font.drawInBatch(
                Component.literal(Integer.toString(health)).withStyle(ChatFormatting.BOLD),
                layout.barLeft() + number.offsetX(),
                layout.hpTop() + number.offsetY(),
                number.color(),
                number.shadow(),
                context.matrix(),
                context.buffer(),
                Font.DisplayMode.SEE_THROUGH,
                0x000000,
                LightTexture.FULL_BRIGHT
        );
    }
}
