package org.liziyowo.mineclash.unit;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import org.liziyowo.mineclash.util.AttributeCompat;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ClashMob 数值定义的注册与查询。
 *
 * <p>模组自带的定义在单位注册时从 jar 内读取（保证实体属性在
 * {@code EntityAttributeCreationEvent} 注册时已经可用）；服务端数据包重载时再次扫描
 * {@code clash_mob} 目录并覆盖，随后将完整定义表同步给客户端。</p>
 */
public final class ClashMobDefinitions {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** 模组 jar 内置定义，永远存在。 */
    private static final Map<ResourceLocation, ClashMobDefinition> BUNDLED = new ConcurrentHashMap<>();
    /** 当前生效的定义（内置 + 数据包覆盖 / 客户端同步结果）。 */
    private static volatile Map<ResourceLocation, ClashMobDefinition> active = Map.of();
    /** 每次生效定义变化时递增，实体据此判断是否需要重新应用属性。 */
    private static final AtomicInteger VERSION = new AtomicInteger();

    private ClashMobDefinitions() {
    }

    /**
     * 读取并缓存模组内置定义。
     */
    public static ClashMobDefinition loadBundled(ResourceLocation id) {
        ClashMobDefinition existing = BUNDLED.get(id);
        if (existing != null) {
            return existing;
        }
        String path = "/data/" + id.getNamespace() + "/clash_mob/" + id.getPath() + ".json";
        InputStream stream = ClashMobDefinitions.class.getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalStateException("Missing bundled ClashMob definition: " + id + " (" + path + ")");
        }
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            ClashMobDefinition definition = parse(id, JsonParser.parseReader(reader));
            BUNDLED.put(id, definition);
            return definition;
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Failed to load bundled ClashMob definition: " + id, e);
        }
    }

    /**
     * 解析并校验一项定义。属性 id 不存在时视为错误。
     */
    public static ClashMobDefinition parse(ResourceLocation id, JsonElement json) {
        DataResult<ClashMobDefinition> result = ClashMobDefinition.CODEC.parse(JsonOps.INSTANCE, json);
        ClashMobDefinition definition = result.result()
                .orElseThrow(() -> new IllegalArgumentException("Invalid ClashMob definition " + id + ": " + result));
        return definition;
    }

    /**
     * 在属性注册表可用后校验定义中的属性 id。
     */
    public static void validate(ResourceLocation id, ClashMobDefinition definition) {
        for (ResourceLocation attributeId : definition.attributes().keySet()) {
            if (AttributeCompat.resolve(attributeId) == null) {
                throw new IllegalArgumentException("Unknown attribute '" + attributeId + "' in ClashMob definition " + id);
            }
        }
    }

    public static ClashMobDefinition get(EntityType<?> type) {
        ClashMobDefinition definition = getOrNull(type);
        return definition == null ? ClashMobDefinition.FALLBACK : definition;
    }

    public static ClashMobDefinition get(ResourceLocation id) {
        ClashMobDefinition definition = getOrNull(id);
        return definition == null ? ClashMobDefinition.FALLBACK : definition;
    }

    public static ClashMobDefinition getOrNull(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return id == null ? null : getOrNull(id);
    }

    public static ClashMobDefinition getOrNull(ResourceLocation id) {
        ClashMobDefinition definition = active.get(id);
        if (definition != null) {
            return definition;
        }
        return BUNDLED.get(id);
    }

    /**
     * 供外部模组或注册辅助器追加代码内定义。
     * 数据包重载仍会覆盖同名 ID。
     */
    public static synchronized void registerBundled(ResourceLocation id, ClashMobDefinition definition) {
        BUNDLED.put(id, definition);
        if (!active.isEmpty()) {
            Map<ResourceLocation, ClashMobDefinition> merged = new HashMap<>(active);
            merged.put(id, definition);
            active = Map.copyOf(merged);
            VERSION.incrementAndGet();
        }
    }

    /**
     * 服务端数据包重载完成：合并内置定义与数据包定义并递增版本号。
     */
    public static void applyReload(Map<ResourceLocation, ClashMobDefinition> loaded) {
        Map<ResourceLocation, ClashMobDefinition> merged = new HashMap<>(BUNDLED);
        merged.putAll(loaded);
        active = Map.copyOf(merged);
        VERSION.incrementAndGet();
        LOGGER.debug("Applied {} ClashMob definitions", active.size());
    }

    /**
     * 客户端收到服务端同步：用服务端定义表覆盖本地定义并递增版本号。
     */
    public static void applySync(Map<ResourceLocation, ClashMobDefinition> synced) {
        Map<ResourceLocation, ClashMobDefinition> merged = new HashMap<>(BUNDLED);
        merged.putAll(synced);
        active = Map.copyOf(merged);
        VERSION.incrementAndGet();
    }

    /**
     * 当前完整定义表（用于同步给客户端）。
     */
    public static Map<ResourceLocation, ClashMobDefinition> activeDefinitions() {
        Map<ResourceLocation, ClashMobDefinition> current = active;
        return current.isEmpty() ? Map.copyOf(BUNDLED) : current;
    }

    public static int version() {
        return VERSION.get();
    }

    /**
     * 任意 {@link ClashUnit} 实体在定义版本变化后重新应用基础属性。
     */
    public static void refreshIfNeeded(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        ClashMobDefinition definition = getOrNull(living.getType());
        if (definition == null && !(living instanceof ClashUnit)) {
            return;
        }
        ClashUnitData data = ClashUnitData.of(living);
        int version = version();
        if (data.appliedDefinitionVersion() == version) {
            return;
        }
        int oldVersion = data.appliedDefinitionVersion();
        if (definition != null) {
            applyDefinition(living, definition);
            if (oldVersion >= 0 && living instanceof ClashMob mob) {
                // 攻击前摇 / 后摇等参数是在目标构造时捕获的，定义变化后重建一次 AI 目标
                mob.onDefinitionChanged(true);
            }
        }
        data.setAppliedDefinitionVersion(version);
    }

    public static void applyDefinition(LivingEntity living, ClashMobDefinition definition) {
        float oldMaxHealth = living.getMaxHealth();
        float oldHealth = living.getHealth();

        definition.applyAttributes(living);

        if (!living.level().isClientSide) {
            float newMaxHealth = living.getMaxHealth();
            if (oldHealth >= oldMaxHealth - 1.0E-4F) {
                living.setHealth(newMaxHealth);
            } else if (oldHealth > newMaxHealth) {
                living.setHealth(newMaxHealth);
            }
        }
    }
}
