package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 等级牌顶部装饰层（英雄/勇者单位上方的金冠）。
 */
public final class BadgeTopLayer implements HealthBarLayer {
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
        ResourceLocation topTexture = badge.topTexture();
        if (topTexture == null) {
            return;
        }
        BadgeGeometry.Box box = BadgeGeometry.compute(context);
        if (box.topHeight() <= 0.0F) {
            return;
        }
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(topTexture));
        HealthBarDraw.quad(consumer, context.matrix(),
                box.left(), box.top(), box.width(), box.topHeight(),
                0.0F, 0.0F, 1.0F, 1.0F, 0xFFFFFFFF);
    }
}
