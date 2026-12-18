package org.liziyowo.mineclash.client.healthbar.layer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.liziyowo.mineclash.CRConfig;
import org.liziyowo.mineclash.client.healthbar.BadgeBoostRenderer;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeMetrics;
import org.liziyowo.mineclash.client.healthbar.HealthBarBadgeStyle;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarDraw;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayout;
import org.liziyowo.mineclash.client.healthbar.HealthBarStyle;
import org.liziyowo.mineclash.client.healthbar.McFontGlyphs;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 等级牌、其装饰层以及血条数字的绘制层。
 *
 * <p>等级牌几何统一由内部类 {@link Geometry} 计算，避免底图、装饰层、文字层各自
 * 重复计算位置。</p>
 */
public final class BadgeLayers {
    private BadgeLayers() {
    }

    private static boolean badgeVisible(HealthBarLayout layout) {
        return CRConfig.ENABLE_LEVEL_BADGE.get()
                && (layout.level() > 1 || CRConfig.ALWAYS_RENDER_LEVEL.get());
    }

    /** 等级牌底图、装饰层和文字层共用的几何计算。 */
    private static final class Geometry {
        private static final float FONT_LINE_HEIGHT = 9.0F;

        record Box(float left, float top, float width, float height,
                   float bodyTop, float bodyHeight, float textX, float textY, float topHeight) {
        }

        static Box compute(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            HealthBarBadgeStyle badge = context.badgeStyle();
            float textWidth = HealthBarBadgeMetrics.textWidth(layout.level());
            float paddingX = badge.paddingX();
            float paddingY = badge.paddingY();
            float badgeWidth = HealthBarBadgeMetrics.badgeWidth(layout.level(), badge);
            float bodyHeight = FONT_LINE_HEIGHT + paddingY * 2.0F;
            float topHeight = badge.topTexture() != null ? badge.topHeight() : 0.0F;
            float totalHeight = bodyHeight + topHeight;
            float badgeRight = layout.showBars()
                    ? layout.barLeft() - badge.gap()
                    : badgeWidth / 2.0F;
            // 牌体与血条/护盾条垂直居中，王冠再叠在牌体上方；血条收放时跟随 reveal 移动。
            float attachedBodyTop = -layout.componentHeight() / 2.0F - bodyHeight / 2.0F;
            float centeredBodyTop = -bodyHeight / 2.0F;
            float bodyTop = Mth.lerp(layout.reveal(), centeredBodyTop, attachedBodyTop);
            // 王冠底部略微压进牌体，避免顶部透明边缘与牌体之间出现缝隙。
            float topTrimOverlap = Math.min(1.5F, topHeight * 0.5F);
            float top = bodyTop - topHeight + topTrimOverlap;
            float badgeLeft = badgeRight - badgeWidth;
            float textX = badgeLeft + (badgeWidth - textWidth) / 2.0F;
            float textY = bodyTop + paddingY;
            return new Box(badgeLeft, top, badgeWidth, totalHeight - topTrimOverlap,
                    bodyTop, bodyHeight, textX, textY, topHeight);
        }
    }

    /** 额外升级（boosted）的金色外框。 */
    public static final class Boost implements HealthBarLayer {
        private static final int GOLD_COLOR = 0xFFEEB93A;
        /** 两圈偏移：靠内的偏移填满边框，最外圈决定金边宽度。 */
        private static final float[][] OUTLINE_OFFSETS = {
                {-1.0F, 0.0F}, {1.0F, 0.0F}, {0.0F, -1.0F}, {0.0F, 1.0F},
                {-0.7F, -0.7F}, {0.7F, -0.7F}, {-0.7F, 0.7F}, {0.7F, 0.7F},
                {-2.0F, 0.0F}, {2.0F, 0.0F}, {0.0F, -2.0F}, {0.0F, 2.0F},
                {-1.4F, -1.4F}, {1.4F, -1.4F}, {-1.4F, 1.4F}, {1.4F, 1.4F}
        };

        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!badgeVisible(layout) || BadgeBoostRenderer.shader() == null || !layout.boosted()) {
                return;
            }
            HealthBarBadgeStyle badge = context.badgeStyle();
            Geometry.Box box = Geometry.compute(context);
            for (float[] offset : OUTLINE_OFFSETS) {
                float left = box.left() + offset[0];
                float bodyTop = box.bodyTop() + offset[1];
                VertexConsumer base = context.buffer().getBuffer(
                        MineClashRenderTypes.badgeSilhouette(badge.texture()));
                HealthBarDraw.nineSlice(base, context.matrix(),
                        left, bodyTop, box.width(), box.bodyHeight(),
                        badge.slice(), GOLD_COLOR);

                if (badge.trimTexture() != null) {
                    VertexConsumer trim = context.buffer().getBuffer(
                            MineClashRenderTypes.badgeSilhouette(badge.trimTexture()));
                    HealthBarDraw.nineSlice(trim, context.matrix(),
                            left, bodyTop, box.width(), box.bodyHeight(),
                            badge.slice(), GOLD_COLOR);
                }
                if (badge.topTexture() != null && box.topHeight() > 0.0F) {
                    VertexConsumer top = context.buffer().getBuffer(
                            MineClashRenderTypes.badgeSilhouette(badge.topTexture()));
                    HealthBarDraw.quad(top, context.matrix(),
                            left, box.top() + offset[1], box.width(), box.topHeight(),
                            0.0F, 0.0F, 1.0F, 1.0F, GOLD_COLOR);
                }
            }
        }
    }

    /** 等级牌底图。 */
    public static final class Badge implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!badgeVisible(layout)) {
                return;
            }
            HealthBarBadgeStyle badge = context.badgeStyle();
            Geometry.Box box = Geometry.compute(context);
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(badge.texture()));
            HealthBarDraw.nineSlice(consumer, context.matrix(),
                    box.left(), box.bodyTop(), box.width(), box.bodyHeight(),
                    badge.slice(), layout.badgeColor());
        }
    }

    /** 等级牌装饰层（金冠、金边等），保留贴图原色叠在底图上。 */
    public static final class Trim implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!badgeVisible(layout)) {
                return;
            }
            HealthBarBadgeStyle badge = context.badgeStyle();
            ResourceLocation trimTexture = badge.trimTexture();
            if (trimTexture == null) {
                return;
            }
            Geometry.Box box = Geometry.compute(context);
            VertexConsumer consumer = context.buffer().getBuffer(
                    MineClashRenderTypes.healthBar(trimTexture));
            HealthBarDraw.nineSlice(consumer, context.matrix(),
                    box.left(), box.bodyTop(), box.width(), box.bodyHeight(),
                    badge.slice(), 0xFFFFFFFF);
        }
    }

    /** 等级牌顶部装饰（如英雄单位的金冠）。 */
    public static final class Top implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!badgeVisible(layout)) {
                return;
            }
            HealthBarBadgeStyle badge = context.badgeStyle();
            ResourceLocation topTexture = badge.topTexture();
            if (topTexture == null) {
                return;
            }
            Geometry.Box box = Geometry.compute(context);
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

    /** 等级牌上的等级数字。 */
    public static final class Text implements HealthBarLayer {
        private static final int[][] OUTLINE_OFFSETS = {
                {-1, 0}, {1, 0}, {0, -1}, {0, 1},
                {-1, -1}, {1, -1}, {-1, 1}, {1, 1}
        };

        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            if (!badgeVisible(layout)) {
                return;
            }
            HealthBarBadgeStyle badge = context.badgeStyle();
            Geometry.Box box = Geometry.compute(context);
            String text = Integer.toString(layout.level());
            if (badge.textOutline()) {
                for (int[] offset : OUTLINE_OFFSETS) {
                    McFontGlyphs.draw(
                            context.buffer(),
                            context.matrix(),
                            text,
                            box.textX() + offset[0],
                            box.textY() + offset[1],
                            badge.textOutlineColor(),
                            true,
                            false
                    );
                }
            }
            McFontGlyphs.draw(
                    context.buffer(),
                    context.matrix(),
                    text,
                    box.textX(),
                    box.textY(),
                    badge.textColor(),
                    true,
                    badge.textShadow()
            );
        }
    }

    /** 血条上方的生命值数字，当前仅塔样式启用。 */
    public static final class HealthNumber implements HealthBarLayer {
        @Override
        public void render(HealthBarContext context) {
            HealthBarLayout layout = context.layout();
            HealthBarStyle.HealthNumberStyle number = context.style().healthNumber();
            if (!number.show() || !layout.showBars()) {
                return;
            }
            int health = Math.max(0, Mth.ceil(context.entity().getHealth()));
            String text = Integer.toString(health);
            float x = layout.barLeft() + number.offsetX();
            if (number.centered()) {
                float textWidth = McFontGlyphs.width(text, true);
                x = layout.barLeft() + (layout.barWidth() - textWidth) * 0.5F + number.offsetX();
            }
            McFontGlyphs.draw(
                    context.buffer(),
                    context.matrix(),
                    text,
                    x,
                    layout.hpTop() + number.offsetY(),
                    number.color(),
                    true,
                    number.shadow()
            );
        }
    }
}
