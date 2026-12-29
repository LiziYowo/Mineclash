package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.api.LevelScale;
import org.liziyowo.mineclash.MineClash;

import java.util.Objects;
import java.util.Optional;

/**
 * 卡牌稀有度定义。
 *
 * <p>稀有度属于卡牌而不是生物。定义文件位于
 * {@code data/<namespace>/clash_rarity/<id>.json}，卡牌通过稀有度 id 引用。</p>
 *
 * <p>{@code min_level} / {@code max_level} 决定该稀有度卡牌的等级范围；
 * {@code frame} 是卡牌边框贴图，
 * {@code evolved_frame} / {@code heroic_frame} 为觉醒、勇者状态的边框贴图覆盖，
 * 缺省时回落到 {@code frame}。</p>
 *
 * <p>{@link #UNDEFINED} 只在卡牌引用的稀有度不存在时作为回退使用。</p>
 */
public record CardRarityDefinition(
        int minLevel,
        int maxLevel,
        ResourceLocation frame,
        Optional<ResourceLocation> evolvedFrame,
        Optional<ResourceLocation> heroicFrame
) {
    public static final ResourceLocation UNDEFINED_ID =
            ResourceLocation.fromNamespaceAndPath(MineClash.MODID, "undefined");

    /** 卡牌引用的稀有度不存在时的回退定义。 */
    public static final CardRarityDefinition UNDEFINED = new CardRarityDefinition(
            LevelScale.MIN, 16,
            ResourceLocation.fromNamespaceAndPath(MineClash.MODID, "textures/card/frame/undefined.png"),
            Optional.empty(), Optional.empty());

    public static final Codec<CardRarityDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(LevelScale.MIN, LevelScale.MAX).fieldOf("min_level").forGetter(CardRarityDefinition::minLevel),
            Codec.intRange(LevelScale.MIN, LevelScale.MAX).fieldOf("max_level").forGetter(CardRarityDefinition::maxLevel),
            ResourceLocation.CODEC.fieldOf("frame").forGetter(CardRarityDefinition::frame),
            ResourceLocation.CODEC.optionalFieldOf("evolved_frame").forGetter(CardRarityDefinition::evolvedFrame),
            ResourceLocation.CODEC.optionalFieldOf("heroic_frame").forGetter(CardRarityDefinition::heroicFrame)
    ).apply(instance, CardRarityDefinition::new));

    public CardRarityDefinition {
        if (minLevel < LevelScale.MIN || maxLevel > LevelScale.MAX || minLevel > maxLevel) {
            throw new IllegalArgumentException("Invalid Clash card rarity level range: " + minLevel + ".." + maxLevel);
        }
        Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(evolvedFrame, "evolvedFrame");
        Objects.requireNonNull(heroicFrame, "heroicFrame");
    }

    /** 按卡牌状态选择边框贴图。勇者与觉醒互斥，二者缺省时回落到稀有度基础边框。 */
    public ResourceLocation frame(boolean evolved, boolean heroic) {
        if (heroic) {
            return heroicFrame.orElse(frame);
        }
        if (evolved) {
            return evolvedFrame.orElse(frame);
        }
        return frame;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(minLevel);
        buf.writeVarInt(maxLevel);
        buf.writeResourceLocation(frame);
        writeOptional(buf, evolvedFrame);
        writeOptional(buf, heroicFrame);
    }

    public static CardRarityDefinition decode(FriendlyByteBuf buf) {
        int minLevel = buf.readVarInt();
        int maxLevel = buf.readVarInt();
        return new CardRarityDefinition(
                minLevel,
                maxLevel,
                buf.readResourceLocation(),
                readOptional(buf),
                readOptional(buf)
        );
    }

    static void writeOptional(FriendlyByteBuf buf, Optional<ResourceLocation> value) {
        buf.writeBoolean(value.isPresent());
        value.ifPresent(buf::writeResourceLocation);
    }

    static Optional<ResourceLocation> readOptional(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readResourceLocation()) : Optional.empty();
    }
}
