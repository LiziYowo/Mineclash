package org.liziyowo.mineclash.entity.health;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.liziyowo.mineclash.CRAttributes;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.MineClash;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 内置生命层定义。行为通过伤害策略、HUD 描述和特质组合，不再使用层类别枚举。
 */
public final class HealthLayerDefinitions {
    private HealthLayerDefinitions() {
    }

    public static final ResourceLocation GENERIC_SHIELD = id("generic_shield");
    public static final ResourceLocation GUARD_SHIELD = id("guard_shield");
    public static final ResourceLocation ROYAL_RECRUITS_SHIELD = id("royal_recruits_shield");
    public static final ResourceLocation SKELETON_GENERAL_SHIELD = id("skeleton_general_shield");

    public static final ResourceLocation GENERIC_EXCESS = id("generic_excess");
    public static final ResourceLocation PEKKA_EXCESS = id("pekka_excess");
    public static final ResourceLocation WITCH_EXCESS = id("witch_excess");

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MineClash.MODID, path);
    }

    private static final Map<ResourceLocation, HealthLayerDefinition> DEFINITIONS = new ConcurrentHashMap<>();

    private static final HealthLayerDefinition.Capacity SHIELD_CAPACITY =
            entity -> (float) entity.getAttributeValue(CRAttributes.SHIELD_HEALTH.get());
    private static final HealthLayerDefinition.Capacity EXCESS_CAPACITY =
            entity -> Math.max(0.0F, entity.getMaxHealth()
                    * (float) entity.getAttributeValue(CRAttributes.EXCESS_HEALTH_RATIO.get()));

    private static final HealthLayerDefinition.Damage SHIELD_DAMAGE =
            new HealthLayerDefinition.Damage(source -> !source.is(DamageTypeTags.BYPASSES_SHIELD), false);
    private static final HealthLayerDefinition.Damage EXCESS_DAMAGE =
            new HealthLayerDefinition.Damage(source -> true, true);

    private static final HealthLayerDefinition.Hud SHIELD_HUD = new HealthLayerDefinition.Hud(false, true, false);
    private static final HealthLayerDefinition.Hud EXCESS_HUD = new HealthLayerDefinition.Hud(true, false, true);

    static {
        register(new HealthLayerDefinition(
                GENERIC_SHIELD, 0, SHIELD_CAPACITY, SHIELD_DAMAGE, SHIELD_HUD, false, List.of()));

        register(new HealthLayerDefinition(
                GUARD_SHIELD, 0, SHIELD_CAPACITY, SHIELD_DAMAGE, SHIELD_HUD, false,
                List.of(
                        shieldSounds(() -> CRSoundEvents.GUARD_SHIELD_BREAK.get()),
                        new HealthLayerEffect.WhileUsable(
                                Attributes.KNOCKBACK_RESISTANCE,
                                modifierId("guard_shield_knockback"), 0.5D)
                )));

        register(new HealthLayerDefinition(
                ROYAL_RECRUITS_SHIELD, 0, SHIELD_CAPACITY, SHIELD_DAMAGE, SHIELD_HUD, false,
                List.of(
                        shieldSounds(() -> CRSoundEvents.RECRUITS_SHIELD_BREAK.get()),
                        new HealthLayerEffect.WhileUsable(
                                Attributes.KNOCKBACK_RESISTANCE,
                                modifierId("royal_recruits_shield_break"), 0.5D)
                )));

        register(new HealthLayerDefinition(
                SKELETON_GENERAL_SHIELD, 0, SHIELD_CAPACITY, SHIELD_DAMAGE, SHIELD_HUD, false,
                List.of(
                        shieldSounds(() -> CRSoundEvents.GUARD_SHIELD_BREAK.get()),
                        new HealthLayerEffect.WhileUsable(
                                Attributes.KNOCKBACK_RESISTANCE,
                                modifierId("skeleton_general_shield_knockback"), 0.5D)
                )));

        register(excessDefinition(GENERIC_EXCESS));
        register(excessDefinition(PEKKA_EXCESS));
        register(excessDefinition(WITCH_EXCESS));
    }

    private static HealthLayerDefinition excessDefinition(ResourceLocation id) {
        return new HealthLayerDefinition(id, 100, EXCESS_CAPACITY, EXCESS_DAMAGE, EXCESS_HUD, true, List.of());
    }

    private static HealthLayerEffect.ShieldSoundEffect shieldSounds(Supplier<SoundEvent> breakSound) {
        return new HealthLayerEffect.ShieldSoundEffect(() -> SoundEvents.SHIELD_BLOCK, breakSound);
    }

    private static ResourceLocation modifierId(String path) {
        return ResourceLocation.fromNamespaceAndPath(MineClash.MODID, path);
    }

    public static void register(HealthLayerDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        HealthLayerDefinition previous = DEFINITIONS.putIfAbsent(definition.id(), definition);
        if (previous != null) {
            throw new IllegalArgumentException("Duplicate health layer definition: " + definition.id());
        }
    }

    public static boolean isRegistered(ResourceLocation id) {
        return DEFINITIONS.containsKey(id);
    }

    public static Map<ResourceLocation, HealthLayerDefinition> all() {
        return Map.copyOf(DEFINITIONS);
    }

    public static HealthLayerDefinition get(ResourceLocation id) {
        return DEFINITIONS.get(id);
    }
}
