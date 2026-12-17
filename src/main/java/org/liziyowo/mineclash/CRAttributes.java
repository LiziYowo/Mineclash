package org.liziyowo.mineclash;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * MineClash 添加的自定义实体属性。
 */
public final class CRAttributes {

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, MineClash.MODID);

    /** 护盾上限。未定义时为 0。 */
    public static final DeferredHolder<Attribute, Attribute> SHIELD_HEALTH = ATTRIBUTES.register("shield_health",
            () -> new RangedAttribute("attribute.name.mineclash.shield_health", 0.0D, 0.0D, 1024.0D)
                    .setSyncable(true));

    /** 溢出生命上限相对最大生命值的比例。未定义时为 0。 */
    public static final DeferredHolder<Attribute, Attribute> OVERFLOW_HEALTH_RATIO = ATTRIBUTES.register("overflow_health_ratio",
            () -> new RangedAttribute("attribute.name.mineclash.overflow_health_ratio", 0.0D, 0.0D, 10.0D)
                    .setSyncable(true));

    /**
     * 给所有拥有属性表的生物补上这两个模组属性；默认值为 0。
     */
    public static void onAttributeModification(EntityAttributeModificationEvent event) {
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            if (!event.has(type, SHIELD_HEALTH)) {
                event.add(type, SHIELD_HEALTH, 0.0D);
            }
            if (!event.has(type, OVERFLOW_HEALTH_RATIO)) {
                event.add(type, OVERFLOW_HEALTH_RATIO, 0.0D);
            }
        }
    }

    private CRAttributes() {
    }
}
