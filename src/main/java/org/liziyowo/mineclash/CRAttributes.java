package org.liziyowo.mineclash;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/**
 * MineClash 添加的自定义实体属性。
 */
public final class CRAttributes {

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, MineClash.MODID);

    /** 护盾上限。未定义时为 0。 */
    public static final RegistryObject<Attribute> SHIELD_HEALTH = ATTRIBUTES.register("shield_health",
            () -> new RangedAttribute("attribute.name.mineclash.shield_health", 0.0D, 0.0D, 1024.0D)
                    .setSyncable(true));

    /** 过量生命上限相对最大生命值的比例。未定义时为 0。 */
    public static final RegistryObject<Attribute> EXCESS_HEALTH_RATIO = ATTRIBUTES.register("excess_health_ratio",
            () -> new RangedAttribute("attribute.name.mineclash.excess_health_ratio", 0.0D, 0.0D, 10.0D)
                    .setSyncable(true));

    /** 1.20.1 没有 1.21 的 player.entity_interaction_range；攻击距离统一用这个属性。 */
    public static final RegistryObject<Attribute> ATTACK_RANGE = ATTRIBUTES.register("attack_range",
            () -> new RangedAttribute("attribute.name.mineclash.attack_range", 1.2D, 0.0D, 64.0D)
                    .setSyncable(true));

    /** 1.20.1 没有 1.21 的 generic.step_height；数据定义仍可覆盖，实际值写入 maxUpStep。 */
    public static final RegistryObject<Attribute> STEP_HEIGHT = ATTRIBUTES.register("step_height",
            () -> new RangedAttribute("attribute.name.mineclash.step_height", 0.6D, 0.0D, 4.0D)
                    .setSyncable(true));

    /**
     * 给所有拥有属性表的生物补上这两个模组属性；默认值为 0。
     */
    public static void onAttributeModification(EntityAttributeModificationEvent event) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            if (!event.has(type, SHIELD_HEALTH.get())) {
                event.add(type, SHIELD_HEALTH.get(), 0.0D);
            }
            if (!event.has(type, EXCESS_HEALTH_RATIO.get())) {
                event.add(type, EXCESS_HEALTH_RATIO.get(), 0.0D);
            }
            if (!event.has(type, ATTACK_RANGE.get())) {
                event.add(type, ATTACK_RANGE.get(), 1.2D);
            }
            if (!event.has(type, STEP_HEIGHT.get())) {
                event.add(type, STEP_HEIGHT.get(), 0.6D);
            }
        }
    }

    private CRAttributes() {
    }
}
