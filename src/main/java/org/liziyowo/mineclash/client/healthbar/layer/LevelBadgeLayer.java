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
        BadgeGeometry.Box box = BadgeGeometry.compute(context);

        VertexConsumer consumer = context.buffer().getBuffer(MineClashRenderTypes.healthBar(badge.texture()));
        HealthBarDraw.nineSlice(consumer, context.matrix(),
                box.left(), box.top(), box.width(), box.height(),
                badge.slice(), layout.badgeColor());

        font.drawInBatch(
                text,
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
