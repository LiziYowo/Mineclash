package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.List;

/**
 * 以卡牌落点为中心的局部水平偏移，单位是方块。
 *
 * <p>{@code x} 为正表示施放者右侧，{@code z} 为正表示施放者前方。
 * JSON 里写作 {@code [x, z]}。</p>
 */
public record LocalOffset(float x, float z) {
    public static final LocalOffset ZERO = new LocalOffset(0.0F, 0.0F);

    public static final Codec<LocalOffset> CODEC = Codec.FLOAT.listOf().comapFlatMap(
            values -> values.size() == 2
                    ? DataResult.success(new LocalOffset(values.get(0), values.get(1)))
                    : DataResult.error(() -> "Expected a local offset [x, z], got " + values.size() + " values"),
            offset -> List.of(offset.x(), offset.z())
    );

    public LocalOffset {
        if (!Float.isFinite(x) || !Float.isFinite(z)) {
            throw new IllegalArgumentException("Local offset must be finite: [" + x + ", " + z + "]");
        }
    }

    public LocalOffset add(LocalOffset other) {
        return new LocalOffset(x + other.x, z + other.z);
    }
}
