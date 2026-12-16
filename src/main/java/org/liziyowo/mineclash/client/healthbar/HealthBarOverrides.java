package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 客户端样式覆写 API。
 *
 * <p>默认规则仍由 {@link HealthBarStyleSelector} 决定；其它模组或客户端逻辑可以针对单个
 * 客户端实体强制指定血条/护盾/等级牌样式 ID，或标记 {@code boosted} 状态以使用强化等级牌。
 * 覆写使用弱引用键，不会阻止实体被回收。</p>
 */
public final class HealthBarOverrides {
    private static final Map<LivingEntity, ResourceLocation> BAR_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<LivingEntity, ResourceLocation> SHIELD_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<LivingEntity, ResourceLocation> BADGE_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<LivingEntity> BOOSTED =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private HealthBarOverrides() {
    }

    public static void setBarStyle(LivingEntity entity, ResourceLocation styleId) {
        BAR_STYLES.put(Objects.requireNonNull(entity, "entity"), Objects.requireNonNull(styleId, "styleId"));
    }

    public static void setShieldStyle(LivingEntity entity, ResourceLocation styleId) {
        SHIELD_STYLES.put(Objects.requireNonNull(entity, "entity"), Objects.requireNonNull(styleId, "styleId"));
    }

    public static void setBadgeStyle(LivingEntity entity, ResourceLocation styleId) {
        BADGE_STYLES.put(Objects.requireNonNull(entity, "entity"), Objects.requireNonNull(styleId, "styleId"));
    }

    public static void setBoosted(LivingEntity entity, boolean boosted) {
        Objects.requireNonNull(entity, "entity");
        if (boosted) {
            BOOSTED.add(entity);
        } else {
            BOOSTED.remove(entity);
        }
    }

    public static boolean isBoosted(LivingEntity entity) {
        return BOOSTED.contains(entity);
    }

    public static void clear(LivingEntity entity) {
        BAR_STYLES.remove(entity);
        SHIELD_STYLES.remove(entity);
        BADGE_STYLES.remove(entity);
        BOOSTED.remove(entity);
    }

    public static ResourceLocation getBarStyleOverride(LivingEntity entity) {
        return BAR_STYLES.get(entity);
    }

    public static ResourceLocation getShieldStyleOverride(LivingEntity entity) {
        return SHIELD_STYLES.get(entity);
    }

    public static ResourceLocation getBadgeStyleOverride(LivingEntity entity) {
        return BADGE_STYLES.get(entity);
    }
}
