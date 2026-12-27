package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/**
 * 等级牌样式，与血条样式解耦。
 *
 * <p>基础底图 {@link #texture()} 会按队伍色或固定色染色；{@link #trimTexture()} 是覆盖在基础底图
 * 之上的装饰层（金冠、金边等），保持贴图原色绘制。</p>
 */
public record HealthBarBadgeStyle(
        int priority,
        boolean hero,
        boolean evolved,
        boolean shield,
        ResourceLocation texture,
        ResourceLocation trimTexture,
        ResourceLocation topTexture,
        float topHeight,
        HealthBarStyle.Slice slice,
        float paddingX,
        float paddingY,
        float gap,
        float minWidth,
        BadgeColorMode colorMode,
        int color,
        int textColor,
        boolean textShadow,
        boolean textOutline,
        int textOutlineColor,
        HealthBarStyle.EntityMatch entityMatch
) {
    public HealthBarBadgeStyle {
        Objects.requireNonNull(texture, "texture");
        Objects.requireNonNull(slice, "slice");
        Objects.requireNonNull(colorMode, "colorMode");
        Objects.requireNonNull(entityMatch, "entityMatch");
        if (paddingX < 0.0F || paddingY < 0.0F || gap < 0.0F || minWidth < 0.0F || topHeight < 0.0F) {
            throw new IllegalArgumentException("badge paddings must be non-negative");
        }
    }

    public enum BadgeColorMode {
        /** 跟随队伍颜色；没有队伍时退回默认蓝色。 */
        TEAM,
        /** 使用 {@link #color()}（白色表示原样使用贴图颜色）。 */
        FIXED
    }

    public boolean matches(boolean hero, boolean evolved, boolean shield) {
        return this.hero == hero
                && this.evolved == evolved
                && this.shield == shield;
    }

    public static final HealthBarBadgeStyle DEFAULT = new HealthBarBadgeStyle(
            0,
            false,
            false,
            false,
            ResourceLocation.fromNamespaceAndPath("mineclash", "textures/gui/healthbar/badge.png"),
            null,
            null,
            0.0F,
            new HealthBarStyle.Slice(16, 16, 4.0F, 4.0F, 4.0F, 4.0F),
            3.0F,
            3.0F,
            0.0F,
            0.0F,
            BadgeColorMode.TEAM,
            0xFFFFFFFF,
            0xFFFFFFFF,
            true,
            false,
            0xFF3A260E,
            HealthBarStyle.EntityMatch.ANY
    );

}
