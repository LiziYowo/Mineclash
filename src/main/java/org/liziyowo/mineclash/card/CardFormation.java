package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * 卡牌单位在落点周围的排布方式。
 *
 * <p>方向以施放者朝向为准：XY 平面中 +X 是右侧，+Z 是前方。
 * 这些阵型对应《皇室战争》里常见的部署形状：直线、三角、方形、星形、六边形和散布。
 * 无法用固定阵型表达的排布使用 {@link #CUSTOM} 配合显式坐标。</p>
 */
public enum CardFormation implements StringRepresentable {
    POINT("point"),
    LINE("line"),
    TRIANGLE("triangle"),
    SQUARE("square"),
    STAR("star"),
    HEXAGON("hexagon"),
    SCATTER("scatter"),
    CUSTOM("custom");

    public static final Codec<CardFormation> CODEC = StringRepresentable.fromEnum(CardFormation::values);

    private final String name;

    CardFormation(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
