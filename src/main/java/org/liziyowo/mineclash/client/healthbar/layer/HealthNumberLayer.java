package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDigits;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarSprites;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 血条上方的生命值数字。当前仅塔样式启用。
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
        VertexConsumer consumer = context.buffer().getBuffer(
                MineClashRenderTypes.healthBar(HealthBarSprites.ATLAS));
        HealthBarDigits.draw(consumer, context.matrix(), health,
                layout.barLeft() + number.offsetX(),
                layout.hpTop() + number.offsetY(),
                number.color(), number.shadow());
    }
}
