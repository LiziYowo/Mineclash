package org.liziyowo.mineclash.unit;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.liziyowo.mineclash.CRAttributes;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 一个 Clash 单位的基础参数定义。
 *
 * <p>定义文件只描述单位的稀有度、觉醒/勇者能力标记与基础属性；
 * 攻击间隔、技能冷却等战斗行为参数属于生物行为，不通过定义数据驱动。</p>
 *
 * <p>默认定义随模组打包在 {@code data/mineclash/clash_mob/<实体id>.json}，
 * 服务端数据包可以覆盖它们；修改后通过 {@link ClashMobDefinitions} 同步给客户端。</p>
 */
public record ClashMobDefinition(
        ClashUnit.Rarity rarity,
        boolean evolvable,
        boolean heroic,
        Map<ResourceLocation, Double> attributes
) {
    public static final double DEFAULT_MAX_HEALTH = 20.0D;
    public static final double DEFAULT_ATTACK_DAMAGE = 1.0D;
    public static final double DEFAULT_MOVEMENT_SPEED = 0.2D;
    public static final double DEFAULT_FOLLOW_RANGE = 64.0D;
    public static final double DEFAULT_KNOCKBACK_RESISTANCE = 0.5D;
    public static final double DEFAULT_ENTITY_INTERACTION_RANGE = 1.2D;
    public static final double DEFAULT_SHIELD_HEALTH = 0.0D;
    public static final double DEFAULT_OVERFLOW_HEALTH_RATIO = 0.0D;

    public static final ClashMobDefinition FALLBACK =
            new ClashMobDefinition(ClashUnit.Rarity.UNDEFINED, false, false, Map.of());

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Codec<ClashUnit.Rarity> RARITY_CODEC = Codec.STRING.xmap(
            value -> ClashUnit.Rarity.valueOf(value.toUpperCase(Locale.ROOT)),
            value -> value.name().toLowerCase(Locale.ROOT)
    );

    public static final Codec<ClashMobDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RARITY_CODEC.optionalFieldOf("rarity", ClashUnit.Rarity.UNDEFINED).forGetter(ClashMobDefinition::rarity),
            Codec.BOOL.optionalFieldOf("evolvable", false).forGetter(ClashMobDefinition::evolvable),
            Codec.BOOL.optionalFieldOf("heroic", false).forGetter(ClashMobDefinition::heroic),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.DOUBLE)
                    .optionalFieldOf("attributes", Map.<ResourceLocation, Double>of())
                    .forGetter(ClashMobDefinition::attributes)
    ).apply(instance, ClashMobDefinition::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClashMobDefinition> STREAM_CODEC = StreamCodec.of(
            (buf, definition) -> definition.encode(buf),
            ClashMobDefinition::decode
    );

    public ClashMobDefinition {
        rarity = Objects.requireNonNull(rarity, "rarity");
        attributes = Map.copyOf(Objects.requireNonNull(attributes, "attributes"));
    }

    /**
     * 基础属性集合：所有 ClashMob 共享的默认属性 + 定义中的覆盖值。
     */
    public AttributeSupplier.Builder createAttributes() {
        AttributeSupplier.Builder builder = Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_MAX_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, DEFAULT_ATTACK_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, DEFAULT_MOVEMENT_SPEED)
                .add(Attributes.FOLLOW_RANGE, DEFAULT_FOLLOW_RANGE)
                .add(Attributes.KNOCKBACK_RESISTANCE, DEFAULT_KNOCKBACK_RESISTANCE)
                .add(Attributes.ENTITY_INTERACTION_RANGE, DEFAULT_ENTITY_INTERACTION_RANGE)
                .add(Attributes.STEP_HEIGHT, 0.6D)
                .add(CRAttributes.SHIELD_HEALTH, DEFAULT_SHIELD_HEALTH)
                .add(CRAttributes.OVERFLOW_HEALTH_RATIO, DEFAULT_OVERFLOW_HEALTH_RATIO);
        applyAttributes(builder);
        return builder;
    }

    private void applyAttributes(AttributeSupplier.Builder builder) {
        for (Map.Entry<ResourceLocation, Double> entry : attributes.entrySet()) {
            Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(entry.getKey()).orElse(null);
            if (attribute == null) {
                throw new IllegalArgumentException("Unknown attribute '" + entry.getKey() + "'");
            }
            builder.add(attribute, entry.getValue());
        }
    }

    /**
     * 把定义中的基础属性写入一个已创建的实体。
     *
     * <p>先恢复所有基础属性的默认值，再应用定义中的覆盖值，保证数据包移除某一项时
     * 该属性会回到默认值而不是保留旧值。</p>
     */
    public void applyAttributes(LivingEntity entity) {
        resetDefaults(entity);
        for (Map.Entry<ResourceLocation, Double> entry : attributes.entrySet()) {
            Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(entry.getKey()).orElse(null);
            if (attribute == null) {
                LOGGER.warn("Unknown attribute '{}' in ClashMob definition", entry.getKey());
                continue;
            }
            setBaseValue(entity, attribute, entry.getValue());
        }
    }

    private static void resetDefaults(LivingEntity entity) {
        setBaseValue(entity, Attributes.MAX_HEALTH, DEFAULT_MAX_HEALTH);
        setBaseValue(entity, Attributes.ATTACK_DAMAGE, DEFAULT_ATTACK_DAMAGE);
        setBaseValue(entity, Attributes.MOVEMENT_SPEED, DEFAULT_MOVEMENT_SPEED);
        setBaseValue(entity, Attributes.FOLLOW_RANGE, DEFAULT_FOLLOW_RANGE);
        setBaseValue(entity, Attributes.KNOCKBACK_RESISTANCE, DEFAULT_KNOCKBACK_RESISTANCE);
        setBaseValue(entity, Attributes.ENTITY_INTERACTION_RANGE, DEFAULT_ENTITY_INTERACTION_RANGE);
        setBaseValue(entity, Attributes.STEP_HEIGHT, 0.6D);
        setBaseValue(entity, CRAttributes.SHIELD_HEALTH, DEFAULT_SHIELD_HEALTH);
        setBaseValue(entity, CRAttributes.OVERFLOW_HEALTH_RATIO, DEFAULT_OVERFLOW_HEALTH_RATIO);
    }

    private static void setBaseValue(LivingEntity entity, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(rarity);
        buf.writeBoolean(evolvable);
        buf.writeBoolean(heroic);
        buf.writeVarInt(attributes.size());
        for (Map.Entry<ResourceLocation, Double> entry : attributes.entrySet()) {
            buf.writeResourceLocation(entry.getKey());
            buf.writeDouble(entry.getValue());
        }
    }

    public static ClashMobDefinition decode(FriendlyByteBuf buf) {
        ClashUnit.Rarity rarity = buf.readEnum(ClashUnit.Rarity.class);
        boolean evolvable = buf.readBoolean();
        boolean heroic = buf.readBoolean();
        int attributeCount = buf.readVarInt();
        if (attributeCount < 0 || attributeCount > 1024) {
            throw new IllegalArgumentException("Invalid ClashMob attribute count: " + attributeCount);
        }
        Map<ResourceLocation, Double> attributes = new HashMap<>();
        for (int i = 0; i < attributeCount; i++) {
            attributes.put(buf.readResourceLocation(), buf.readDouble());
        }
        return new ClashMobDefinition(rarity, evolvable, heroic, attributes);
    }
}
