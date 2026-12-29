package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import java.util.Objects;
import java.util.Optional;

/**
 * 卡牌召唤生物时的登场效果，写在部署组 JSON 的 {@code summon_effect} 中。
 *
 * <p>这是实体没有实现 {@link CardSummonAware} 时使用的通用后备。效果只依赖实体的
 * 通用属性（位置、攻击力、碰撞箱）和卡牌数据，所以原版生物、其他模组生物和本模组
 * 生物都可以使用同一种配置，不需要继承 {@code ClashMob}。</p>
 *
 * <pre>
 * "summon_effect": {
 *   "type": "slam",
 *   "radius": 2.2,
 *   "damage_multiplier": 1.6,
 *   "knockback": 0.6,
 *   "sound": "mineclash:entity.mega_knight.heavy_hit"
 * }
 * </pre>
 */
public record CardSummonEffect(
        Type type,
        float radius,
        float damageMultiplier,
        float flatDamage,
        float knockback,
        int stunTicks,
        Optional<ResourceLocation> sound,
        Optional<ResourceLocation> evolvedSound
) {
    public static final float DEFAULT_RADIUS = 2.0F;
    public static final float MAX_RADIUS = 32.0F;
    public static final int MAX_STUN_TICKS = 20 * 10;

    public static final Codec<CardSummonEffect> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Type.CODEC.fieldOf("type").forGetter(CardSummonEffect::type),
            Codec.floatRange(0.0F, MAX_RADIUS)
                    .optionalFieldOf("radius", DEFAULT_RADIUS).forGetter(CardSummonEffect::radius),
            Codec.floatRange(0.0F, 100.0F)
                    .optionalFieldOf("damage_multiplier", 1.0F).forGetter(CardSummonEffect::damageMultiplier),
            Codec.floatRange(0.0F, 1_000_000.0F)
                    .optionalFieldOf("damage", 0.0F).forGetter(CardSummonEffect::flatDamage),
            Codec.floatRange(0.0F, 8.0F)
                    .optionalFieldOf("knockback", 0.0F).forGetter(CardSummonEffect::knockback),
            Codec.intRange(0, MAX_STUN_TICKS)
                    .optionalFieldOf("stun_ticks", 0).forGetter(CardSummonEffect::stunTicks),
            ResourceLocation.CODEC.optionalFieldOf("sound").forGetter(CardSummonEffect::sound),
            ResourceLocation.CODEC.optionalFieldOf("evolved_sound").forGetter(CardSummonEffect::evolvedSound)
    ).apply(instance, CardSummonEffect::new));

    public CardSummonEffect {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(evolvedSound, "evolvedSound");
        if (!Float.isFinite(radius) || radius <= 0.0F || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("Invalid card summon effect radius: " + radius);
        }
        if (!Float.isFinite(damageMultiplier) || damageMultiplier < 0.0F) {
            throw new IllegalArgumentException("Invalid card summon effect damage_multiplier: " + damageMultiplier);
        }
        if (!Float.isFinite(flatDamage) || flatDamage < 0.0F) {
            throw new IllegalArgumentException("Invalid card summon effect damage: " + flatDamage);
        }
        if (!Float.isFinite(knockback) || knockback < 0.0F) {
            throw new IllegalArgumentException("Invalid card summon effect knockback: " + knockback);
        }
        if (stunTicks < 0 || stunTicks > MAX_STUN_TICKS) {
            throw new IllegalArgumentException("Invalid card summon effect stun_ticks: " + stunTicks);
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeFloat(radius);
        buf.writeFloat(damageMultiplier);
        buf.writeFloat(flatDamage);
        buf.writeFloat(knockback);
        buf.writeVarInt(stunTicks);
        writeOptionalSound(buf, sound);
        writeOptionalSound(buf, evolvedSound);
    }

    public static CardSummonEffect decode(FriendlyByteBuf buf) {
        Type type = buf.readEnum(Type.class);
        float radius = buf.readFloat();
        float damageMultiplier = buf.readFloat();
        float flatDamage = buf.readFloat();
        float knockback = buf.readFloat();
        int stunTicks = buf.readVarInt();
        Optional<ResourceLocation> sound = readOptionalSound(buf);
        Optional<ResourceLocation> evolvedSound = readOptionalSound(buf);
        return new CardSummonEffect(type, radius, damageMultiplier, flatDamage, knockback, stunTicks,
                sound, evolvedSound);
    }

    private static void writeOptionalSound(FriendlyByteBuf buf, Optional<ResourceLocation> sound) {
        buf.writeBoolean(sound.isPresent());
        sound.ifPresent(buf::writeResourceLocation);
    }

    private static Optional<ResourceLocation> readOptionalSound(FriendlyByteBuf buf) {
        return buf.readBoolean() ? Optional.of(buf.readResourceLocation()) : Optional.empty();
    }

    /** 登场效果类型。每种类型使用同一组参数中相关的那部分。 */
    public enum Type implements StringRepresentable {
        SLAM("slam"),
        ZAP("zap");

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;

        Type(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
