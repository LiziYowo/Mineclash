package org.liziyowo.mineclash.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.ForgeRegistries;
import org.liziyowo.mineclash.CRAttributes;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 1.21.1 数据定义和属性 API 到 1.20.1 的兼容解析。
 *
 * <p>老版本数据包/内置 JSON 继续使用 1.21.1 的属性 id；
 * 1.20.1 缺少的两个属性由模组自己补上，其他属性查 Forge 注册表。</p>
 */
public final class AttributeCompat {

    private static final ResourceLocation ENTITY_INTERACTION_RANGE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "player.entity_interaction_range");
    private static final ResourceLocation STEP_HEIGHT =
            ResourceLocation.fromNamespaceAndPath("minecraft", "generic.step_height");

    private AttributeCompat() {
    }

    public static Attribute resolve(ResourceLocation id) {
        if (ENTITY_INTERACTION_RANGE.equals(id)) {
            return CRAttributes.ATTACK_RANGE.get();
        }
        if (STEP_HEIGHT.equals(id)) {
            return CRAttributes.STEP_HEIGHT.get();
        }
        return ForgeRegistries.ATTRIBUTES.getValue(id);
    }

    public static UUID modifierUuid(ResourceLocation id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }
}
