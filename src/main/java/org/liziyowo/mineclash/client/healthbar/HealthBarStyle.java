package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;

import java.util.Objects;

/**
 * 血条的外观资源与几何参数。
 *
 * <p>当前只有内置默认样式；后续接入数据驱动样式时，具体的资源路径、九宫格边距、
 * 高度和间距都从这里读取，渲染层不需要关心贴图细节。</p>
 */
public record HealthBarStyle(
        ResourceLocation trackTexture,
        ResourceLocation fillTexture,
        ResourceLocation badgeTexture,
        Slice barSlice,
        Slice badgeSlice,
        float barHeight,
        float shieldHeight,
        float gap,
        float badgePadding,
        float badgeGap,
        float fillInset
) {
    public HealthBarStyle {
        Objects.requireNonNull(trackTexture, "trackTexture");
        Objects.requireNonNull(fillTexture, "fillTexture");
        Objects.requireNonNull(badgeTexture, "badgeTexture");
        Objects.requireNonNull(barSlice, "barSlice");
        Objects.requireNonNull(badgeSlice, "badgeSlice");
        if (barHeight <= 0.0F || shieldHeight <= 0.0F) {
            throw new IllegalArgumentException("bar heights must be positive");
        }
        if (gap < 0.0F || badgePadding < 0.0F || badgeGap < 0.0F || fillInset < 0.0F) {
            throw new IllegalArgumentException("paddings and gaps must be non-negative");
        }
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

    public static final HealthBarStyle DEFAULT = new HealthBarStyle(
            MineClash.prefix("textures/gui/healthbar/track.png"),
            MineClash.prefix("textures/gui/healthbar/fill.png"),
            MineClash.prefix("textures/gui/healthbar/badge.png"),
            new Slice(16, 6, 4.0F, 4.0F, 2.0F, 2.0F),
            new Slice(16, 16, 4.0F, 4.0F, 4.0F, 4.0F),
            6.0F,
            5.0F,
            1.0F,
            3.0F,
            1.0F,
            1.0F
    );
}
