package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.ShieldBarStyle;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 主血条与右侧溢出段共用的绘制层。
 *
 * <p>填充、掉血拖尾、受击闪烁现在由总生命动画统一驱动，所以同一组图层同时负责
 * 主段和溢出段，避免两者各自维护一套绘制逻辑。</p>
 */
public final class BarLayers {
    private static final float MIN_TRAIL = 0.002F;
    private static final int HEALTH_TRAIL_COLOR = 0xC8FFF0D8;
    private static final float MAX_FLASH_ALPHA = 160.0F;
    private static final float SEGMENT_DIVIDER_WIDTH = 2.0F;

    private BarLayers() {
    }

    private static float fillInset(HealthBarContext context) {
        HealthBarStyle style = context.style();
        return style.showAsShield() ? context.shieldStyle().fillInset() : style.fillInset();
    }

    private static float barHeight(HealthBarContext context) {
        HealthBarStyle style = context.style();
        return style.showAsShield() ? context.shieldStyle().height() : style.barHeight();
    }

    private static ResourceLocation fillTexture(HealthBarContext context) {
        HealthBarStyle style = context.style();
        return style.showAsShield() ? context.shieldStyle().fillTexture() : style.fillTexture();
    }

    /** 主血条外框（整体宽度包含右侧溢出段）。 */
    public static final class Track implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars()) {
                return;
            }
            HealthBarStyle style = context.style();
            boolean asShield = style.showAsShield();
            ShieldBarStyle shieldStyle = context.shieldStyle();
            ResourceLocation texture = asShield ? shieldStyle.trackTexture() : style.trackTexture();
            float height = asShield ? shieldStyle.height() : style.barHeight();
            HealthBarStyle.Slice slice = asShield ? shieldStyle.slice() : style.barSlice();
            float trackWidth = layout.barWidth()
                    + (layout.hasExcessExtension() ? layout.excessTrackWidth() : 0.0F);
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(texture));
            HealthBarDraw.nineSlice(consumer, context.matrix(),
                    layout.barLeft(), layout.hpTop(), trackWidth, height,
                    slice, 0xFFFFFFFF);
        }
    }

    /** 主血条和溢出段的当前血量填充。 */
    public static final class Fill implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars()) {
                return;
            }
            float inset = fillInset(context);
            float innerY = layout.hpTop() + inset;
            float innerHeight = barHeight(context) - inset * 2.0F;
            ResourceLocation texture = fillTexture(context);
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(texture));

            float healthRatio = layout.healthRatio();
            if (healthRatio > 0.0F) {
                HealthBarDraw.quad(consumer, context.matrix(),
                        layout.barLeft() + inset, innerY,
                        layout.mainFillWidth(inset) * healthRatio, innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, layout.hpColor());
            }

            float excessFillWidth = layout.excessFillWidth();
            if (excessFillWidth > 0.0F) {
                float halfDivider = HealthBarLayout.EXCESS_DIVIDER_WIDTH * 0.5F;
                float innerWidth = excessFillWidth - halfDivider - inset;
                if (innerWidth > 0.0F) {
                    HealthBarDraw.quad(consumer, context.matrix(),
                            layout.barLeft() + layout.barWidth() + halfDivider, innerY,
                            innerWidth, innerHeight,
                            0.0F, 0.0F, 1.0F, 1.0F, layout.excessColor());
                }
            }
        }
    }

    /** 主血条和溢出段共用的掉血拖尾。 */
    public static final class Trail implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars()) {
                return;
            }
            float inset = fillInset(context);
            float innerX = layout.barLeft() + inset;
            float innerY = layout.hpTop() + inset;
            float innerWidth = layout.mainFillWidth(inset);
            float innerHeight = barHeight(context) - inset * 2.0F;
            ResourceLocation texture = fillTexture(context);
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(texture));

            float healthTrail = layout.healthTrail();
            float healthRatio = layout.healthRatio();
            if (healthTrail > healthRatio + MIN_TRAIL) {
                HealthBarDraw.quad(consumer, context.matrix(),
                        innerX + innerWidth * healthRatio, innerY,
                        innerWidth * (healthTrail - healthRatio), innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, HEALTH_TRAIL_COLOR);
            }

            float excessTrackWidth = layout.excessTrackWidth();
            if (excessTrackWidth > 0.0F) {
                float halfDivider = HealthBarLayout.EXCESS_DIVIDER_WIDTH * 0.5F;
                float right = layout.barLeft() + layout.barWidth()
                        + excessTrackWidth - inset;
                float excessFillWidth = layout.excessFillWidth();
                float innerFillWidth = excessFillWidth > 0.0F
                        ? Math.max(0.0F, excessFillWidth - halfDivider - inset)
                        : 0.0F;
                float trailStart = layout.barLeft() + layout.barWidth()
                        + halfDivider + innerFillWidth;
                float trailWidth = right - trailStart;
                if (trailWidth > 0.0F) {
                    HealthBarDraw.quad(consumer, context.matrix(),
                            trailStart, innerY, trailWidth, innerHeight,
                            0.0F, 0.0F, 1.0F, 1.0F, layout.excessTrailColor());
                }
            }
        }
    }

    /** 主血条和溢出段共用的受击/回复白闪。 */
    public static final class HitFlash implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars() || layout.hitFlash() <= 0.0F) {
                return;
            }
            int alpha = (int) (Math.min(1.0F, layout.hitFlash()) * MAX_FLASH_ALPHA);
            if (alpha <= 0) {
                return;
            }
            int color = (alpha << 24) | 0xFFFFFF;
            float inset = fillInset(context);
            float innerY = layout.hpTop() + inset;
            float innerHeight = barHeight(context) - inset * 2.0F;
            ResourceLocation texture = fillTexture(context);
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(texture));

            float healthRatio = layout.healthRatio();
            if (healthRatio > 0.0F) {
                HealthBarDraw.quad(consumer, context.matrix(),
                        layout.barLeft() + inset, innerY,
                        layout.mainFillWidth(inset) * healthRatio, innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, color);
            }

            float excessFillWidth = layout.excessFillWidth();
            if (excessFillWidth > 0.0F) {
                float halfDivider = HealthBarLayout.EXCESS_DIVIDER_WIDTH * 0.5F;
                float innerWidth = excessFillWidth - halfDivider - inset;
                if (innerWidth > 0.0F) {
                    HealthBarDraw.quad(consumer, context.matrix(),
                            layout.barLeft() + layout.barWidth() + halfDivider, innerY,
                            innerWidth, innerHeight,
                            0.0F, 0.0F, 1.0F, 1.0F, color);
                }
            }
        }
    }

    /** 分段血条内部的竖向分隔线。 */
    public static final class SegmentDivider implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            HealthBarStyle style = context.style();
            int segments = style.segments();
            if (!layout.showBars() || segments <= 1) {
                return;
            }
            float inset = fillInset(context);
            float innerX = layout.barLeft() + inset;
            float innerY = layout.hpTop() + inset;
            float innerWidth = layout.mainFillWidth(inset);
            float innerHeight = barHeight(context) - inset * 2.0F;
            if (innerWidth <= 0.0F) {
                return;
            }
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(style.dividerTexture()));
            for (int i = 1; i < segments; i++) {
                float centerX = innerX + innerWidth * i / segments;
                HealthBarDraw.quad(consumer, context.matrix(),
                        centerX - SEGMENT_DIVIDER_WIDTH / 2.0F, innerY,
                        SEGMENT_DIVIDER_WIDTH, innerHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, 0xFFFFFFFF);
            }
        }
    }

    /** 主血条与溢出段之间的 1px 黑色分隔线。 */
    public static final class ExcessDivider implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!layout.showBars() || !layout.hasExcessExtension()) {
                return;
            }
            float height = barHeight(context);
            float left = layout.barLeft() + layout.barWidth()
                    - HealthBarLayout.EXCESS_DIVIDER_WIDTH * 0.5F;
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(fillTexture(context)));
            HealthBarDraw.quad(consumer, context.matrix(),
                    left, layout.hpTop(),
                    HealthBarLayout.EXCESS_DIVIDER_WIDTH, height,
                    0.0F, 0.0F, 1.0F, 1.0F, 0xFF000000);
        }
    }
}
