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
 * 等级牌装饰层：金冠、金边等，保持贴图原色叠加在底图之上。
 */
public final class BadgeTrimLayer implements HealthBarLayer {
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
        ResourceLocation trimTexture = badge.trimTexture();
        if (trimTexture != null) {
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(trimTexture));
            HealthBarDraw.nineSlice(consumer, context.matrix(),
                    box.left(), box.bodyTop(), box.width(), box.bodyHeight(),
                    badge.slice(), 0xFFFFFFFF);
        }
    }
}
