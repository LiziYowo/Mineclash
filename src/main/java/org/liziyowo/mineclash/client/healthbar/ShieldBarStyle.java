package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

/**
 * 护盾小血条的外观资源与几何参数。
 */
public record ShieldBarStyle(
        int priority,
        float height,
        float gap,
        float fillInset,
        ResourceLocation trackTexture,
        ResourceLocation fillTexture,
        HealthBarStyle.Slice slice,
        HealthBarStyle.EntityMatch entityMatch
) {
    public ShieldBarStyle {
        Objects.requireNonNull(trackTexture, "trackTexture");
        Objects.requireNonNull(fillTexture, "fillTexture");
        Objects.requireNonNull(slice, "slice");
        Objects.requireNonNull(entityMatch, "entityMatch");
        if (height <= 0.0F) {
            throw new IllegalArgumentException("height must be positive");
        }
        if (gap < 0.0F || fillInset < 0.0F || fillInset * 2.0F >= height) {
            throw new IllegalArgumentException("invalid shield padding");
        }
    }

    public static final ShieldBarStyle DEFAULT = new ShieldBarStyle(
            0,
            5.0F,
            0.0F,
            1.0F,
            ResourceLocation.fromNamespaceAndPath("mineclash", "textures/gui/healthbar/track.png"),
            ResourceLocation.fromNamespaceAndPath("mineclash", "textures/gui/healthbar/fill.png"),
            new HealthBarStyle.Slice(16, 6, 4.0F, 4.0F, 2.0F, 2.0F),
            HealthBarStyle.EntityMatch.ANY
    );
}
