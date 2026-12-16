package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;

import java.util.Objects;

/**
 * 主血条的外观资源与几何参数。
 *
 * <p>样式由 {@code assets/<namespace>/healthbar/styles/*.json} 定义，经
 * {@link HealthBarStyleManager} 加载；渲染层只消费解析后的对象。</p>
 */
public record HealthBarStyle(
        int priority,
        boolean tower,
        boolean evolved,
        float minMaxHealth,
        float width,
        float barHeight,
        float fillInset,
        boolean showAsShield,
        int segments,
        ResourceLocation trackTexture,
        ResourceLocation fillTexture,
        ResourceLocation dividerTexture,
        Slice barSlice,
        BadgeStyle badge,
        HealthNumberStyle healthNumber,
        EvolutionMarkerStyle evolutionMarker,
        boolean showWhenFull
) {
    public HealthBarStyle {
        Objects.requireNonNull(trackTexture, "trackTexture");
        Objects.requireNonNull(fillTexture, "fillTexture");
        Objects.requireNonNull(dividerTexture, "dividerTexture");
        Objects.requireNonNull(barSlice, "barSlice");
        Objects.requireNonNull(badge, "badge");
        Objects.requireNonNull(healthNumber, "healthNumber");
        Objects.requireNonNull(evolutionMarker, "evolutionMarker");
        if (width <= 0.0F || barHeight <= 0.0F) {
            throw new IllegalArgumentException("width and barHeight must be positive");
        }
        if (fillInset < 0.0F || fillInset * 2.0F >= barHeight) {
            throw new IllegalArgumentException("fillInset must be non-negative and smaller than half the bar height");
        }
        if (minMaxHealth < 0.0F) {
            throw new IllegalArgumentException("minMaxHealth must be non-negative");
        }
        if (segments < 1) {
            throw new IllegalArgumentException("segments must be at least 1");
        }
    }

    public enum BadgeColorMode {
        /** 跟随队伍颜色；没有队伍时退回默认蓝色。 */
        TEAM,
        /** 使用 {@link BadgeStyle#color()}（白色表示原样使用贴图颜色）。 */
        FIXED
    }

    /**
     * 九宫格贴图参数：UV 边距按贴图像素换算，布局边距直接使用界面像素。
     */
    public record Slice(int textureWidth, int textureHeight, float left, float right, float top, float bottom) {
        public Slice {
            if (textureWidth <= 0 || textureHeight <= 0) {
                throw new IllegalArgumentException("texture size must be positive");
            }
            if (left < 0.0F || right < 0.0F || top < 0.0F || bottom < 0.0F
                    || left + right > textureWidth || top + bottom > textureHeight) {
                throw new IllegalArgumentException("invalid nine-slice margins");
            }
        }
    }

    public record BadgeStyle(
            ResourceLocation texture,
            Slice slice,
            float padding,
            float gap,
            float minWidth,
            BadgeColorMode colorMode,
            int color,
            int textColor,
            boolean textShadow
    ) {
        public BadgeStyle {
            Objects.requireNonNull(texture, "badge texture");
            Objects.requireNonNull(slice, "badge slice");
            Objects.requireNonNull(colorMode, "badge colorMode");
            if (padding < 0.0F || gap < 0.0F || minWidth < 0.0F) {
                throw new IllegalArgumentException("badge paddings must be non-negative");
            }
        }
    }

    public record HealthNumberStyle(
            boolean show,
            int color,
            boolean shadow,
            float offsetX,
            float offsetY
    ) {
    }

    /**
     * 进化紫色标记：相对等级牌左上角定位；offsetY 以等级牌竖直中心为基准。
     */
    public record EvolutionMarkerStyle(
            ResourceLocation texture,
            float width,
            float height,
            float offsetX,
            float offsetY
    ) {
        public EvolutionMarkerStyle {
            Objects.requireNonNull(texture, "evolution marker texture");
            if (width <= 0.0F || height <= 0.0F) {
                throw new IllegalArgumentException("evolution marker size must be positive");
            }
        }
    }

    public static final EvolutionMarkerStyle DEFAULT_MARKER = new EvolutionMarkerStyle(
            MineClash.prefix("textures/gui/healthbar/evolution_marker.png"),
            10.0F,
            10.0F,
            -10.0F,
            0.0F
    );

    public static final HealthBarStyle DEFAULT = new HealthBarStyle(
            0,
            false,
            false,
            0.0F,
            40.0F,
            6.0F,
            1.0F,
            false,
            1,
            MineClash.prefix("textures/gui/healthbar/track.png"),
            MineClash.prefix("textures/gui/healthbar/fill.png"),
            MineClash.prefix("textures/gui/healthbar/divider.png"),
            new Slice(16, 6, 4.0F, 4.0F, 2.0F, 2.0F),
            new BadgeStyle(
                    MineClash.prefix("textures/gui/healthbar/badge.png"),
                    new Slice(16, 16, 4.0F, 4.0F, 4.0F, 4.0F),
                    3.0F,
                    1.0F,
                    0.0F,
                    BadgeColorMode.TEAM,
                    0xFFFFFFFF,
                    0xFFFFFFFF,
                    true
            ),
            new HealthNumberStyle(false, 0xFFFFFFFF, true, 0.0F, -10.0F),
            DEFAULT_MARKER,
            false
    );
}
