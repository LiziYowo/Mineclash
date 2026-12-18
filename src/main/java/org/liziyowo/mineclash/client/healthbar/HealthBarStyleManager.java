package org.liziyowo.mineclash.client.healthbar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 血条/护盾/等级牌样式注册表，支持 JSON 重载和按样式 ID 查询。
 */
public final class HealthBarStyleManager {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile List<HealthBarStyle> barStyles = List.of(HealthBarStyle.DEFAULT);
    private static volatile List<ShieldBarStyle> shieldStyles = List.of(ShieldBarStyle.DEFAULT);
    private static volatile List<HealthBarBadgeStyle> badgeStyles = List.of(HealthBarBadgeStyle.DEFAULT);
    private static volatile Map<ResourceLocation, HealthBarStyle> barStylesById = Map.of();
    private static volatile Map<ResourceLocation, ShieldBarStyle> shieldStylesById = Map.of();
    private static volatile Map<ResourceLocation, HealthBarBadgeStyle> badgeStylesById = Map.of();

    private HealthBarStyleManager() {
    }

    public static List<HealthBarStyle> barStyles() {
        return barStyles;
    }

    public static List<ShieldBarStyle> shieldStyles() {
        return shieldStyles;
    }

    public static List<HealthBarBadgeStyle> badgeStyles() {
        return badgeStyles;
    }

    public static HealthBarStyle barStyle(ResourceLocation id) {
        return barStylesById.get(id);
    }

    public static ShieldBarStyle shieldStyle(ResourceLocation id) {
        return shieldStylesById.get(id);
    }

    public static HealthBarBadgeStyle badgeStyle(ResourceLocation id) {
        return badgeStylesById.get(id);
    }

    public static void replace(Map<ResourceLocation, JsonElement> data) {
        List<HealthBarStyle> bars = new ArrayList<>();
        List<ShieldBarStyle> shields = new ArrayList<>();
        Map<ResourceLocation, HealthBarStyle> barsById = new HashMap<>();
        Map<ResourceLocation, ShieldBarStyle> shieldsById = new HashMap<>();
        Map<ResourceLocation, HealthBarBadgeStyle> badgesById = new LinkedHashMap<>();
        Map<ResourceLocation, JsonObject> pendingBadgeFamilies = new LinkedHashMap<>();

        List<Map.Entry<ResourceLocation, JsonElement>> entries = new ArrayList<>(data.entrySet());
        entries.sort(Comparator.comparing(entry -> entry.getKey().toString()));

        for (Map.Entry<ResourceLocation, JsonElement> entry : entries) {
            if (!(entry.getValue() instanceof JsonObject json)) {
                LOGGER.error("Health bar style {} is not a JSON object", entry.getKey());
                continue;
            }
            try {
                String type = GsonHelper.getAsString(json, "type", "bar");
                switch (type.toLowerCase(Locale.ROOT)) {
                    case "bar" -> {
                        HealthBarStyle style = parseBarStyle(json);
                        bars.add(style);
                        barsById.put(entry.getKey(), style);
                    }
                    case "shield" -> {
                        ShieldBarStyle style = parseShieldStyle(json);
                        shields.add(style);
                        shieldsById.put(entry.getKey(), style);
                    }
                    case "badge" -> {
                        if (json.has("variants")) {
                            pendingBadgeFamilies.put(entry.getKey(), json);
                        } else {
                            badgesById.put(entry.getKey(), parseBadgeStyle(json));
                        }
                    }
                    default -> LOGGER.error("Health bar style {} has unknown type '{}'", entry.getKey(), type);
                }
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to parse health bar style {}", entry.getKey(), exception);
            }
        }

        List<PendingBadgeFamily> badgeFamilies = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonObject> pending : pendingBadgeFamilies.entrySet()) {
            try {
                JsonObject baseJson = pending.getValue().deepCopy();
                JsonElement variantsElement = baseJson.remove("variants");
                // 带 variants 的表文件以“未觉醒、未勇者、无盾牌”的状态作为默认样式。
                baseJson.addProperty("hero", false);
                baseJson.addProperty("evolved", false);
                baseJson.addProperty("shield", false);
                badgesById.put(pending.getKey(), parseBadgeStyle(baseJson));
                if (variantsElement == null || variantsElement.isJsonNull()) {
                    continue;
                }
                if (!variantsElement.isJsonObject()) {
                    LOGGER.error("Badge style {} has a 'variants' field that is not a JSON object", pending.getKey());
                    continue;
                }
                badgeFamilies.add(new PendingBadgeFamily(
                        pending.getKey(), baseJson, variantsElement.getAsJsonObject()));
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to parse health bar style {}", pending.getKey(), exception);
            }
        }

        // 显式给出的平铺样式优先于 variants 自动生成的同 ID 样式，便于旧资源包继续覆盖单个变体。
        for (PendingBadgeFamily family : badgeFamilies) {
            List<Map.Entry<String, JsonElement>> variantEntries =
                    new ArrayList<>(family.variants().entrySet());
            variantEntries.sort((a, b) -> a.getKey().compareTo(b.getKey()));
            for (Map.Entry<String, JsonElement> variantEntry : variantEntries) {
                try {
                    if (!(variantEntry.getValue() instanceof JsonObject variantJson)) {
                        LOGGER.error("Badge variant '{}' of style {} is not a JSON object",
                                variantEntry.getKey(), family.id());
                        continue;
                    }
                    BadgeVariantKey key = parseBadgeVariantKey(variantEntry.getKey());
                    JsonObject merged = mergeJson(family.baseJson(), variantJson);
                    merged.addProperty("hero", key.hero());
                    merged.addProperty("evolved", key.evolved());
                    merged.addProperty("shield", key.shield());
                    merged.remove("variants");
                    HealthBarBadgeStyle style = parseBadgeStyle(merged);
                    ResourceLocation variantId = variantId(family.id(), key.suffix());
                    if (badgesById.containsKey(variantId)) {
                        LOGGER.warn("Badge variant {} from {} conflicts with an existing style; keeping the existing style",
                                variantId, family.id());
                    } else {
                        badgesById.put(variantId, style);
                    }
                } catch (RuntimeException exception) {
                    LOGGER.error("Failed to parse badge variant '{}' of style {}",
                            variantEntry.getKey(), family.id(), exception);
                }
            }
        }

        List<HealthBarBadgeStyle> badges = new ArrayList<>(badgesById.values());
        bars.sort((a, b) -> {
            int byPriority = Integer.compare(b.priority(), a.priority());
            if (byPriority != 0) {
                return byPriority;
            }
            int byEntityMatch = Boolean.compare(
                    b.entityMatch().isConstrained(), a.entityMatch().isConstrained());
            if (byEntityMatch != 0) {
                return byEntityMatch;
            }
            return Float.compare(b.minMaxHealth(), a.minMaxHealth());
        });
        shields.sort((a, b) -> {
            int byPriority = Integer.compare(b.priority(), a.priority());
            if (byPriority != 0) {
                return byPriority;
            }
            return Boolean.compare(
                    b.entityMatch().isConstrained(), a.entityMatch().isConstrained());
        });
        badges.sort((a, b) -> {
            int byPriority = Integer.compare(b.priority(), a.priority());
            if (byPriority != 0) {
                return byPriority;
            }
            return Boolean.compare(
                    b.entityMatch().isConstrained(), a.entityMatch().isConstrained());
        });

        barStyles = bars.isEmpty() ? List.of(HealthBarStyle.DEFAULT) : List.copyOf(bars);
        shieldStyles = shields.isEmpty() ? List.of(ShieldBarStyle.DEFAULT) : List.copyOf(shields);
        badgeStyles = badges.isEmpty() ? List.of(HealthBarBadgeStyle.DEFAULT) : List.copyOf(badges);
        barStylesById = barsById.isEmpty() ? Map.of() : Map.copyOf(barsById);
        shieldStylesById = shieldsById.isEmpty() ? Map.of() : Map.copyOf(shieldsById);
        badgeStylesById = badgesById.isEmpty() ? Map.of() : Map.copyOf(badgesById);
        LOGGER.info("Loaded {} health bar styles, {} shield styles and {} badge styles",
                barStyles.size(), shieldStyles.size(), badgeStyles.size());
    }

    private static HealthBarStyle parseBarStyle(JsonObject json) {
        int priority = GsonHelper.getAsInt(json, "priority", 0);
        float minMaxHealth = GsonHelper.getAsFloat(json, "minMaxHealth", 0.0F);
        float width = GsonHelper.getAsFloat(json, "width");
        float barHeight = GsonHelper.getAsFloat(json, "barHeight", 6.0F);
        float fillInset = GsonHelper.getAsFloat(json, "fillInset", 1.0F);
        boolean showAsShield = GsonHelper.getAsBoolean(json, "showAsShield", false);
        int segments = GsonHelper.getAsInt(json, "segments", 1);
        ResourceLocation trackTexture = ResourceLocation.parse(GsonHelper.getAsString(json, "trackTexture"));
        ResourceLocation fillTexture = ResourceLocation.parse(GsonHelper.getAsString(json, "fillTexture"));
        ResourceLocation dividerTexture = ResourceLocation.parse(GsonHelper.getAsString(
                json, "dividerTexture", HealthBarStyle.DEFAULT.dividerTexture().toString()));
        HealthBarStyle.Slice barSlice = parseSlice(GsonHelper.getAsJsonObject(json, "barSlice"));
        JsonObject healthNumberJson = json.has("healthNumber")
                ? GsonHelper.getAsJsonObject(json, "healthNumber")
                : new JsonObject();
        HealthBarStyle.HealthNumberStyle healthNumber = parseHealthNumber(healthNumberJson);
        boolean showWhenFull = GsonHelper.getAsBoolean(json, "showWhenFull", false);
        float anchorOffset = GsonHelper.getAsFloat(json, "anchorOffset", 0.4F);
        float scale = GsonHelper.getAsFloat(json, "scale", 1.0F);
        HealthBarStyle.EntityMatch entityMatch = parseEntityMatch(json);
        return new HealthBarStyle(
                priority,
                minMaxHealth,
                width,
                barHeight,
                fillInset,
                showAsShield,
                segments,
                trackTexture,
                fillTexture,
                dividerTexture,
                barSlice,
                healthNumber,
                showWhenFull,
                anchorOffset,
                scale,
                entityMatch
        );
    }

    private static ShieldBarStyle parseShieldStyle(JsonObject json) {
        int priority = GsonHelper.getAsInt(json, "priority", 0);
        float height = GsonHelper.getAsFloat(json, "height", 5.0F);
        float gap = GsonHelper.getAsFloat(json, "gap", 0.0F);
        float fillInset = GsonHelper.getAsFloat(json, "fillInset", 1.0F);
        ResourceLocation trackTexture = ResourceLocation.parse(GsonHelper.getAsString(json, "trackTexture"));
        ResourceLocation fillTexture = ResourceLocation.parse(GsonHelper.getAsString(json, "fillTexture"));
        HealthBarStyle.Slice slice = parseSlice(GsonHelper.getAsJsonObject(json, "slice"));
        return new ShieldBarStyle(priority, height, gap, fillInset, trackTexture, fillTexture, slice,
                parseEntityMatch(json));
    }

    private static HealthBarBadgeStyle parseBadgeStyle(JsonObject json) {
        int priority = GsonHelper.getAsInt(json, "priority", 0);
        boolean hero = GsonHelper.getAsBoolean(json, "hero", false);
        boolean evolved = GsonHelper.getAsBoolean(json, "evolved", false);
        boolean shield = GsonHelper.getAsBoolean(json, "shield", false);
        ResourceLocation texture = ResourceLocation.parse(GsonHelper.getAsString(json, "texture"));
        ResourceLocation trimTexture = null;
        if (json.has("trimTexture")) {
            String raw = GsonHelper.getAsString(json, "trimTexture");
            if (!raw.isBlank()) {
                trimTexture = ResourceLocation.parse(raw);
            }
        }
        ResourceLocation topTexture = null;
        if (json.has("topTexture")) {
            String raw = GsonHelper.getAsString(json, "topTexture");
            if (!raw.isBlank()) {
                topTexture = ResourceLocation.parse(raw);
            }
        }
        float topHeight = GsonHelper.getAsFloat(json, "topHeight", 0.0F);
        HealthBarStyle.Slice slice = parseSlice(GsonHelper.getAsJsonObject(json, "slice"));
        float paddingX = GsonHelper.getAsFloat(json, "paddingX",
                GsonHelper.getAsFloat(json, "padding", 3.0F));
        float paddingY = GsonHelper.getAsFloat(json, "paddingY",
                GsonHelper.getAsFloat(json, "padding", 3.0F));
        float gap = GsonHelper.getAsFloat(json, "gap", 0.0F);
        float minWidth = GsonHelper.getAsFloat(json, "minWidth", 0.0F);
        String mode = GsonHelper.getAsString(json, "colorMode", "team").toLowerCase(Locale.ROOT);
        HealthBarBadgeStyle.BadgeColorMode colorMode = switch (mode) {
            case "team" -> HealthBarBadgeStyle.BadgeColorMode.TEAM;
            case "fixed" -> HealthBarBadgeStyle.BadgeColorMode.FIXED;
            default -> throw new IllegalArgumentException("unknown badge colorMode '" + mode + "'");
        };
        int color = parseColor(GsonHelper.getAsString(json, "color", "#FFFFFF"), 0xFFFFFFFF);
        int textColor = parseColor(GsonHelper.getAsString(json, "textColor", "#FFFFFF"), 0xFFFFFFFF);
        boolean textShadow = GsonHelper.getAsBoolean(json, "textShadow", true);
        boolean textOutline = GsonHelper.getAsBoolean(json, "textOutline", false);
        int textOutlineColor = parseColor(
                GsonHelper.getAsString(json, "textOutlineColor", "#3A260E"), 0xFF3A260E);
        HealthBarStyle.EntityMatch entityMatch = parseEntityMatch(json);
        return new HealthBarBadgeStyle(
                priority,
                hero,
                evolved,
                shield,
                texture,
                trimTexture,
                topTexture,
                topHeight,
                slice,
                paddingX,
                paddingY,
                gap,
                minWidth,
                colorMode,
                color,
                textColor,
                textShadow,
                textOutline,
                textOutlineColor,
                entityMatch
        );
    }

    /**
     * 读取可选的实体匹配条件：
     * entityId/entityIds（实体类型 ID）、entityTypeTag/entityTypeTags（实体类型标签）、
     * entityTag/entityTags（实体类型标签的别名）。每个字段可写字符串或字符串数组。
     */
    private static HealthBarStyle.EntityMatch parseEntityMatch(JsonObject json) {
        List<ResourceLocation> entityIds = parseResourceLocations(json, "entityIds", "entityId");
        List<ResourceLocation> entityTypeTagIds =
                parseResourceLocations(json, "entityTypeTags", "entityTypeTag", "entityTags", "entityTag");
        if (entityIds.isEmpty() && entityTypeTagIds.isEmpty()) {
            return HealthBarStyle.EntityMatch.ANY;
        }
        List<TagKey<EntityType<?>>> entityTypeTags = new ArrayList<>();
        for (ResourceLocation id : entityTypeTagIds) {
            entityTypeTags.add(TagKey.create(Registries.ENTITY_TYPE, id));
        }
        return new HealthBarStyle.EntityMatch(entityIds, entityTypeTags);
    }

    private static List<ResourceLocation> parseResourceLocations(JsonObject json, String... keys) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (String raw : readStrings(json, keys)) {
            ids.add(ResourceLocation.parse(raw));
        }
        return ids;
    }

    private static List<String> readStrings(JsonObject json, String... keys) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        for (String key : keys) {
            JsonElement element = json.get(key);
            if (element == null || element.isJsonNull()) {
                continue;
            }
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                values.add(element.getAsString());
            } else if (element.isJsonArray()) {
                for (JsonElement item : element.getAsJsonArray()) {
                    if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) {
                        throw new IllegalArgumentException("'" + key + "' must contain only strings");
                    }
                    values.add(item.getAsString());
                }
            } else {
                throw new IllegalArgumentException("'" + key + "' must be a string or an array of strings");
            }
        }
        return List.copyOf(values);
    }

    private static BadgeVariantKey parseBadgeVariantKey(String rawKey) {
        String normalized = rawKey.trim().toLowerCase(Locale.ROOT)
                .replace('+', '_')
                .replace('-', '_');
        boolean hero = false;
        boolean evolved = false;
        boolean shield = false;
        for (String token : normalized.split("_")) {
            if (token.isEmpty()) {
                continue;
            }
            switch (token) {
                case "hero" -> hero = true;
                case "evolved" -> evolved = true;
                case "shield" -> shield = true;
                default -> throw new IllegalArgumentException("unknown badge variant '" + rawKey + "'");
            }
        }
        if (hero && evolved) {
            throw new IllegalArgumentException("badge variant cannot combine hero and evolved: " + rawKey);
        }
        if (!hero && !evolved && !shield) {
            throw new IllegalArgumentException("badge variant has no known state: " + rawKey);
        }
        StringBuilder suffix = new StringBuilder();
        if (hero) {
            suffix.append("hero");
        }
        if (evolved) {
            if (suffix.length() > 0) {
                suffix.append('_');
            }
            suffix.append("evolved");
        }
        if (shield) {
            if (suffix.length() > 0) {
                suffix.append('_');
            }
            suffix.append("shield");
        }
        return new BadgeVariantKey(hero, evolved, shield, suffix.toString());
    }

    private static JsonObject mergeJson(JsonObject base, JsonObject overlay) {
        JsonObject result = base.deepCopy();
        for (Map.Entry<String, JsonElement> entry : overlay.entrySet()) {
            JsonElement current = result.get(entry.getKey());
            JsonElement replacement = entry.getValue();
            if (current != null && current.isJsonObject() && replacement.isJsonObject()) {
                result.add(entry.getKey(),
                        mergeJson(current.getAsJsonObject(), replacement.getAsJsonObject()));
            } else {
                result.add(entry.getKey(), replacement.deepCopy());
            }
        }
        return result;
    }

    private static ResourceLocation variantId(ResourceLocation baseId, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(
                baseId.getNamespace(), baseId.getPath() + "_" + suffix);
    }

    private static HealthBarStyle.HealthNumberStyle parseHealthNumber(JsonObject json) {
        boolean show = GsonHelper.getAsBoolean(json, "show", false);
        int color = parseColor(GsonHelper.getAsString(json, "color", "#FFFFFF"), 0xFFFFFFFF);
        boolean shadow = GsonHelper.getAsBoolean(json, "shadow", true);
        float offsetX = GsonHelper.getAsFloat(json, "offsetX", 0.0F);
        float offsetY = GsonHelper.getAsFloat(json, "offsetY", -10.0F);
        boolean centered = GsonHelper.getAsBoolean(json, "center", false)
                || "center".equalsIgnoreCase(GsonHelper.getAsString(json, "align", "left"));
        return new HealthBarStyle.HealthNumberStyle(show, color, shadow, offsetX, offsetY, centered);
    }

    private static HealthBarStyle.Slice parseSlice(JsonObject json) {
        int textureWidth = GsonHelper.getAsInt(json, "textureWidth");
        int textureHeight = GsonHelper.getAsInt(json, "textureHeight");
        float left = GsonHelper.getAsFloat(json, "left", 0.0F);
        float right = GsonHelper.getAsFloat(json, "right", 0.0F);
        float top = GsonHelper.getAsFloat(json, "top", 0.0F);
        float bottom = GsonHelper.getAsFloat(json, "bottom", 0.0F);
        return new HealthBarStyle.Slice(textureWidth, textureHeight, left, right, top, bottom);
    }

    private static int parseColor(String value, int fallback) {
        String hex = value.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        try {
            if (hex.length() == 6) {
                return 0xFF000000 | Integer.parseInt(hex, 16);
            }
            if (hex.length() == 8) {
                return (int) Long.parseLong(hex, 16);
            }
        } catch (NumberFormatException ignored) {
            // 落到下面并保留 fallback
        }
        LOGGER.warn("Invalid health bar color '{}', using fallback", value);
        return fallback;
    }

    private record PendingBadgeFamily(ResourceLocation id, JsonObject baseJson, JsonObject variants) {
    }

    private record BadgeVariantKey(boolean hero, boolean evolved, boolean shield, String suffix) {
    }
}
