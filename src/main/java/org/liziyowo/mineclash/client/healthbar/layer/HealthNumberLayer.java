package org.liziyowo.mineclash.client.healthbar.layer;

import net.minecraft.util.Mth;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.McFontGlyphs;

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
        McFontGlyphs.draw(
                context.buffer(),
                context.matrix(),
                Integer.toString(health),
                layout.barLeft() + number.offsetX(),
                layout.hpTop() + number.offsetY(),
                number.color(),
                true,
                number.shadow()
        );
    }
}
