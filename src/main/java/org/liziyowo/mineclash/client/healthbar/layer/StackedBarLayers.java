package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 堆叠在主血条上方的附加生命层条（当前主要是护盾）的绘制层。
 *
 * <p>这些图层与右侧溢出段无关；右侧溢出段由 {@link BarLayers} 绘制。</p>
 */
public final class StackedBarLayers {
    private static final float MIN_TRAIL = 0.002F;
    private static final int TRAIL_COLOR = 0xC8D8ECFF;
    private static final float MAX_FLASH_ALPHA = 160.0F;

    private StackedBarLayers() {
    }

    /** 所有堆叠生命层的底槽。 */
    public static final class Track implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars() || layout.layerBars().isEmpty()) {
                return;
            }
            ShieldBarStyle style = context.shieldStyle();
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(style.trackTexture()));
            for (HealthBarLayout.LayerBar bar : layout.layerBars()) {
                HealthBarDraw.nineSlice(consumer, context.matrix(),
                        layout.barLeft(), bar.top(), layout.barWidth(), style.height(),
                        style.slice(), 0xFFFFFFFF);
            }
        }
    }

    /** 所有堆叠生命层的当前填充。 */
    public static final class Fill implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars() || layout.layerBars().isEmpty()) {
                return;
            }
            ShieldBarStyle style = context.shieldStyle();
            float inset = style.fillInset();
            float innerX = layout.barLeft() + inset;
            float innerWidth = layout.barWidth() - inset * 2.0F;
            float innerHeight = style.height() - inset * 2.0F;
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(style.fillTexture()));
            for (HealthBarLayout.LayerBar bar : layout.layerBars()) {
                if (bar.ratio() <= 0.0F) {
                    continue;
                }
                HealthBarDraw.quad(consumer, context.matrix(),
                        innerX, bar.top() + inset, innerWidth * bar.ratio(), innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, bar.color());
            }
        }
    }

    /** 堆叠生命层的掉血拖尾。 */
    public static final class Trail implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars() || layout.layerBars().isEmpty()) {
                return;
            }
            ShieldBarStyle style = context.shieldStyle();
            float inset = style.fillInset();
            float innerX = layout.barLeft() + inset;
            float innerWidth = layout.barWidth() - inset * 2.0F;
            float innerHeight = style.height() - inset * 2.0F;
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(style.fillTexture()));
            for (HealthBarLayout.LayerBar bar : layout.layerBars()) {
                if (bar.trail() <= bar.ratio() + MIN_TRAIL) {
                    continue;
                }
                HealthBarDraw.quad(consumer, context.matrix(),
                        innerX + innerWidth * bar.ratio(), bar.top() + inset,
                        innerWidth * (bar.trail() - bar.ratio()), innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, TRAIL_COLOR);
            }
        }
    }

    /** 堆叠生命层的受击白闪。 */
    public static final class HitFlash implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars() || layout.layerBars().isEmpty()) {
                return;
            }
            ShieldBarStyle style = context.shieldStyle();
            float inset = style.fillInset();
            float innerX = layout.barLeft() + inset;
            float innerWidth = layout.barWidth() - inset * 2.0F;
            float innerHeight = style.height() - inset * 2.0F;
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(style.fillTexture()));
            for (HealthBarLayout.LayerBar bar : layout.layerBars()) {
                if (bar.ratio() <= 0.0F || bar.hitFlash() <= 0.0F) {
                    continue;
                }
                int alpha = (int) (Math.min(1.0F, bar.hitFlash()) * MAX_FLASH_ALPHA);
                if (alpha <= 0) {
                    continue;
                }
                HealthBarDraw.quad(consumer, context.matrix(),
                        innerX, bar.top() + inset, innerWidth * bar.ratio(), innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, (alpha << 24) | 0xFFFFFF);
            }
        }
    }
}
