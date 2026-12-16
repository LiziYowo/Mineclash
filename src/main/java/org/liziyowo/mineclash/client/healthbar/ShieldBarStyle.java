package org.liziyowo.mineclash.client.healthbar;

import java.util.Objects;

/**
 * 护盾小血条的外观资源与几何参数。
 */
public record ShieldBarStyle(
        int priority,
        boolean evolved,
        float height,
        float gap,
        float fillInset,
        HealthBarSprites.Sprite track,
        HealthBarSprites.Sprite fill,
        HealthBarStyle.Slice slice
) {
    public ShieldBarStyle {
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(fill, "fill");
        Objects.requireNonNull(slice, "slice");
        if (height <= 0.0F) {
            throw new IllegalArgumentException("height must be positive");
        }
        if (gap < 0.0F || fillInset < 0.0F || fillInset * 2.0F >= height) {
            throw new IllegalArgumentException("invalid shield padding");
        }
    }

    public static final ShieldBarStyle DEFAULT = new ShieldBarStyle(
            0,
            false,
            5.0F,
            1.0F,
            1.0F,
            HealthBarSprites.TRACK,
            HealthBarSprites.FILL,
            new HealthBarStyle.Slice(16, 6, 4.0F, 4.0F, 2.0F, 2.0F)
    );
}
