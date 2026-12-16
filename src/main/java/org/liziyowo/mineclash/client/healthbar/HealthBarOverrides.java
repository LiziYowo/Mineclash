package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * 客户端样式覆写 API。
 *
 * <p>默认规则仍由 {@link HealthBarStyleSelector} 决定；其它模组或客户端逻辑可以针对单个
 * 客户端实体强制指定某个样式 ID（例如 {@code mineclash:high_3_segments} 或
 * {@code mineclash:medium_shield}）。覆写使用弱引用键，不会阻止实体被回收。</p>
 */
public final class HealthBarOverrides {
    private static final Map<LivingEntity, ResourceLocation> BAR_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<LivingEntity, ResourceLocation> SHIELD_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private HealthBarOverrides() {
    }

    public static void setBarStyle(LivingEntity entity, ResourceLocation styleId) {
        BAR_STYLES.put(Objects.requireNonNull(entity, "entity"), Objects.requireNonNull(styleId, "styleId"));
    }

    public static void setShieldStyle(LivingEntity entity, ResourceLocation styleId) {
        SHIELD_STYLES.put(Objects.requireNonNull(entity, "entity"), Objects.requireNonNull(styleId, "styleId"));
    }

    public static void clear(LivingEntity entity) {
        BAR_STYLES.remove(entity);
        SHIELD_STYLES.remove(entity);
    }

    public static ResourceLocation getBarStyleOverride(LivingEntity entity) {
        return BAR_STYLES.get(entity);
    }

    public static ResourceLocation getShieldStyleOverride(LivingEntity entity) {
        return SHIELD_STYLES.get(entity);
    }
}
