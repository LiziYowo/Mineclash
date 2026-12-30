package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 一组一起部署的同种单位。
 *
 * <p>卡牌 JSON 里的 {@code deploy} 是一个数组，每个元素是一组单位。多个元素可以混合不同生物，
 * 通过 {@code offset} 或显式 {@code positions} 排成前后排、左右翼等组合站位。</p>
 *
 * <pre>
 * "deploy": [
 *   {"unit": "mineclash:barbarian", "count": 5, "formation": "star", "spacing": 0.9},
 *   {"unit": "mineclash:rascal_girl", "count": 2, "formation": "line", "spacing": 0.8, "offset": [0.0, -0.4]},
 *   {"unit": "mineclash:rascal_boy", "count": 1, "formation": "custom", "positions": [[0.0, 0.5]]}
 * ]
 * </pre>
 *
 * <p>阵型与数量约束：</p>
 * <ul>
 *   <li>{@code point}：1 个，落在落点。</li>
 *   <li>{@code line}：任意数量，沿左右方向排成横线，{@code spacing} 为相邻单位中心距。</li>
 *   <li>{@code triangle}：3 个，正三角形，尖角朝前，{@code spacing} 为边长。</li>
 *   <li>{@code square}：4 个，正方形，{@code spacing} 为边长。</li>
 *   <li>{@code star}：5 个，1 个居中 + 4 个斜向分布，{@code spacing} 为中心到外圈的距离。</li>
 *   <li>{@code hexagon}：6 个，正六边形，{@code spacing} 为外接圆半径。</li>
 *   <li>{@code scatter}：任意数量，在 {@code radius} 半径内用黄金角均匀散布。</li>
 *   <li>{@code custom}：必须提供与 {@code count} 等长的 {@code positions}，坐标相对于落点。</li>
 * </ul>
 *
 * <p>{@code offset} 会统一叠加到该组所有位置上；{@code positions} 也支持叠加 offset。</p>
 *
 * <p>{@code leader_group} 可选，默认 -1。大于等于 0 时指向同卡牌 {@code deploy} 数组中另一个组的索引，
 * 本组单位会以被引用组的第一个单位作为队长；被引用组必须只有一个单位，并且自身不能再引用队长。
 * 卡牌部署后会用该关系把随从绑定到队长（例如骷髅军团的 SkeletonServant 归属 General Gerry）。</p>
 *
 * <p>{@code sound} 可选，是释放该部署组时播放的音效事件；{@code end_sound} 可选，
 * 是在该卡牌部署时长结束后播放的尾音。同一张卡的不同部署组可以分别指定音效；
 * 未指定时该组不播放对应音效。</p>
 */
public record CardDeploymentGroup(
        ResourceLocation unit,
        int count,
        CardFormation formation,
        float spacing,
        float radius,
        LocalOffset offset,
        List<LocalOffset> positions,
        int leaderGroup,
        Optional<ResourceLocation> sound,
        Optional<ResourceLocation> endSound
) {
    public static final int MAX_COUNT = 64;
    public static final float MAX_OFFSET = 64.0F;
    public static final float DEFAULT_SPACING = 1.0F;
    public static final float DEFAULT_RADIUS = 2.0F;

    public static final Codec<CardDeploymentGroup> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("unit").forGetter(CardDeploymentGroup::unit),
            Codec.intRange(1, MAX_COUNT).fieldOf("count").forGetter(CardDeploymentGroup::count),
            CardFormation.CODEC.fieldOf("formation").forGetter(CardDeploymentGroup::formation),
            Codec.floatRange(0.0F, MAX_OFFSET)
                    .optionalFieldOf("spacing", DEFAULT_SPACING).forGetter(CardDeploymentGroup::spacing),
            Codec.floatRange(0.0F, MAX_OFFSET)
                    .optionalFieldOf("radius", DEFAULT_RADIUS).forGetter(CardDeploymentGroup::radius),
            LocalOffset.CODEC.optionalFieldOf("offset", LocalOffset.ZERO).forGetter(CardDeploymentGroup::offset),
            LocalOffset.CODEC.listOf().optionalFieldOf("positions", List.of()).forGetter(CardDeploymentGroup::positions),
            Codec.intRange(-1, MAX_COUNT).optionalFieldOf("leader_group", -1)
                    .forGetter(CardDeploymentGroup::leaderGroup),
            ResourceLocation.CODEC.optionalFieldOf("sound").forGetter(CardDeploymentGroup::sound),
            ResourceLocation.CODEC.optionalFieldOf("end_sound").forGetter(CardDeploymentGroup::endSound)
    ).apply(instance, CardDeploymentGroup::new));

    public CardDeploymentGroup {
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(formation, "formation");
        Objects.requireNonNull(offset, "offset");
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(endSound, "endSound");
        if (leaderGroup < -1) {
            throw new IllegalArgumentException("Invalid card deployment leader_group: " + leaderGroup);
        }
        if (count < 1 || count > MAX_COUNT) {
            throw new IllegalArgumentException("Invalid card deployment count: " + count);
        }
        if (!Float.isFinite(spacing) || spacing <= 0.0F || spacing > MAX_OFFSET) {
            throw new IllegalArgumentException("Invalid card deployment spacing: " + spacing);
        }
        if (!Float.isFinite(radius) || radius <= 0.0F || radius > MAX_OFFSET) {
            throw new IllegalArgumentException("Invalid card deployment radius: " + radius);
        }
        requireWithinRange(offset, "offset");
        for (LocalOffset position : positions) {
            requireWithinRange(position, "position");
        }

        if (formation == CardFormation.CUSTOM) {
            if (positions.isEmpty() || positions.size() != count) {
                throw new IllegalArgumentException("Custom card formation requires exactly count positions: count="
                        + count + ", positions=" + positions.size());
            }
        } else if (!positions.isEmpty()) {
            throw new IllegalArgumentException("Card formation '" + formation.getSerializedName()
                    + "' does not use explicit positions");
        }

        switch (formation) {
            case POINT -> requireCount(formation, count, 1);
            case TRIANGLE -> requireCount(formation, count, 3);
            case SQUARE -> requireCount(formation, count, 4);
            case STAR -> requireCount(formation, count, 5);
            case HEXAGON -> requireCount(formation, count, 6);
            case LINE, SCATTER, CUSTOM -> {
            }
        }
        positions = List.copyOf(positions);
    }

    /** 计算该组每个单位的局部水平偏移，不包含世界朝向旋转。 */
    public List<LocalOffset> localPositions() {
        List<LocalOffset> result = new ArrayList<>(count);
        switch (formation) {
            case POINT -> result.add(offset);
            case LINE -> {
                float start = -(count - 1) * spacing / 2.0F;
                for (int i = 0; i < count; i++) {
                    result.add(addOffset(start + i * spacing, 0.0F));
                }
            }
            case TRIANGLE -> {
                float apexZ = spacing / (float) Math.sqrt(3.0D);
                float baseZ = -spacing / (2.0F * (float) Math.sqrt(3.0D));
                result.add(addOffset(0.0F, apexZ));
                result.add(addOffset(-spacing / 2.0F, baseZ));
                result.add(addOffset(spacing / 2.0F, baseZ));
            }
            case SQUARE -> {
                float half = spacing / 2.0F;
                result.add(addOffset(-half, -half));
                result.add(addOffset(half, -half));
                result.add(addOffset(-half, half));
                result.add(addOffset(half, half));
            }
            case STAR -> {
                result.add(offset);
                for (int i = 0; i < 4; i++) {
                    double angle = Math.PI / 4.0D + i * Math.PI / 2.0D;
                    result.add(addOffset((float) Math.cos(angle) * spacing, (float) Math.sin(angle) * spacing));
                }
            }
            case HEXAGON -> {
                for (int i = 0; i < 6; i++) {
                    double angle = Math.PI / 6.0D + i * Math.PI / 3.0D;
                    result.add(addOffset((float) Math.cos(angle) * spacing, (float) Math.sin(angle) * spacing));
                }
            }
            case SCATTER -> {
                if (count == 1) {
                    result.add(offset);
                } else {
                    double goldenAngle = Math.PI * (3.0D - Math.sqrt(5.0D));
                    for (int i = 0; i < count; i++) {
                        float distance = radius * (float) Math.sqrt((i + 0.5D) / count);
                        double angle = i * goldenAngle;
                        result.add(addOffset((float) Math.cos(angle) * distance, (float) Math.sin(angle) * distance));
                    }
                }
            }
            case CUSTOM -> positions.forEach(position -> result.add(offset.add(position)));
        }
        return List.copyOf(result);
    }

    private LocalOffset addOffset(float x, float z) {
        return new LocalOffset(offset.x() + x, offset.z() + z);
    }

    private static void requireCount(CardFormation formation, int count, int expected) {
        if (count != expected) {
            throw new IllegalArgumentException("Card formation '" + formation.getSerializedName()
                    + "' requires " + expected + " units, got " + count);
        }
    }

    private static void requireWithinRange(LocalOffset value, String name) {
        if (Math.abs(value.x()) > MAX_OFFSET || Math.abs(value.z()) > MAX_OFFSET) {
            throw new IllegalArgumentException("Card deployment " + name + " is outside +/-" + MAX_OFFSET
                    + ": [" + value.x() + ", " + value.z() + "]");
        }
    }

    public static CardDeploymentGroup single(ResourceLocation unit) {
        return new CardDeploymentGroup(unit, 1, CardFormation.POINT,
                DEFAULT_SPACING, DEFAULT_RADIUS, LocalOffset.ZERO, List.of(), -1,
                Optional.empty(), Optional.empty());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(unit);
        buf.writeVarInt(count);
        buf.writeEnum(formation);
        buf.writeFloat(spacing);
        buf.writeFloat(radius);
        buf.writeFloat(offset.x());
        buf.writeFloat(offset.z());
        buf.writeVarInt(positions.size());
        for (LocalOffset position : positions) {
            buf.writeFloat(position.x());
            buf.writeFloat(position.z());
        }
        buf.writeVarInt(leaderGroup + 1);
        CardRarityDefinition.writeOptional(buf, sound);
        CardRarityDefinition.writeOptional(buf, endSound);
    }

    public static CardDeploymentGroup decode(FriendlyByteBuf buf) {
        ResourceLocation unit = buf.readResourceLocation();
        int count = buf.readVarInt();
        CardFormation formation = buf.readEnum(CardFormation.class);
        float spacing = buf.readFloat();
        float radius = buf.readFloat();
        LocalOffset offset = new LocalOffset(buf.readFloat(), buf.readFloat());
        int positionCount = buf.readVarInt();
        if (positionCount < 0 || positionCount > MAX_COUNT) {
            throw new IllegalArgumentException("Invalid card deployment position count: " + positionCount);
        }
        List<LocalOffset> positions = new ArrayList<>(positionCount);
        for (int i = 0; i < positionCount; i++) {
            positions.add(new LocalOffset(buf.readFloat(), buf.readFloat()));
        }
        int leaderGroup = buf.readVarInt() - 1;
        Optional<ResourceLocation> sound = CardRarityDefinition.readOptional(buf);
        Optional<ResourceLocation> endSound = CardRarityDefinition.readOptional(buf);
        return new CardDeploymentGroup(unit, count, formation, spacing, radius, offset, positions, leaderGroup,
                sound, endSound);
    }
}
