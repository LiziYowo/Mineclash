package org.liziyowo.mineclash.client.healthbar;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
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

    // 只有 JSON 主动声明 arena 的样式才走内置图集。第三方贴图仍然走原来的九宫格。
    private static volatile Set<Object> arenaStyles = Set.of();

    public static boolean arena(Object style) { return arenaStyles.contains(style); }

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
        Set<Object> arena = Collections.newSetFromMap(new IdentityHashMap<>());
        List<HealthBarStyle> bars = new ArrayList<>();
        List<ShieldBarStyle> shields = new ArrayList<>();
        List<HealthBarBadgeStyle> badges = new ArrayList<>();
        Map<ResourceLocation, HealthBarStyle> barsById = new HashMap<>();
        Map<ResourceLocation, ShieldBarStyle> shieldsById = new HashMap<>();
        Map<ResourceLocation, HealthBarBadgeStyle> badgesById = new HashMap<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : data.entrySet()) {
            if (!(entry.getValue() instanceof JsonObject json)) {
                LOGGER.error("Health bar style {} is not a JSON object", entry.getKey());
                continue;
            }
            try {
                String type = GsonHelper.getAsString(json, "type", "bar");
                switch (type.toLowerCase(Locale.ROOT)) {
                    case "bar" -> {
                        HealthBarStyle style = parseBarStyle(json);
                        if (GsonHelper.getAsBoolean(json, "arena", false)) arena.add(style);
                        bars.add(style);
                        barsById.put(entry.getKey(), style);
                    }
                    case "shield" -> {
                        ShieldBarStyle style = parseShieldStyle(json);
                        if (GsonHelper.getAsBoolean(json, "arena", false)) arena.add(style);
                        shields.add(style);
                        shieldsById.put(entry.getKey(), style);
                    }
                    case "badge" -> {
                        HealthBarBadgeStyle style = parseBadgeStyle(json);
                        if (GsonHelper.getAsBoolean(json, "arena", false)) arena.add(style);
                        badges.add(style);
                        badgesById.put(entry.getKey(), style);
                    }
                    default -> LOGGER.error("Health bar style {} has unknown type '{}'", entry.getKey(), type);
                }
            } catch (RuntimeException exception) {
                LOGGER.error("Failed to parse health bar style {}", entry.getKey(), exception);
            }
        }

        bars.sort((a, b) -> {
            int byPriority = Integer.compare(b.priority(), a.priority());
            if (byPriority != 0) {
                return byPriority;
            }
            return Float.compare(b.minMaxHealth(), a.minMaxHealth());
        });
        shields.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
        badges.sort((a, b) -> Integer.compare(b.priority(), a.priority()));

        arenaStyles = Collections.unmodifiableSet(arena);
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
        boolean tower = GsonHelper.getAsBoolean(json, "tower", false);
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
        return new HealthBarStyle(
                priority,
                tower,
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
                showWhenFull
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
        return new ShieldBarStyle(priority, height, gap, fillInset, trackTexture, fillTexture, slice);
    }

    private static HealthBarBadgeStyle parseBadgeStyle(JsonObject json) {
        int priority = GsonHelper.getAsInt(json, "priority", 0);
        boolean tower = GsonHelper.getAsBoolean(json, "tower", false);
        boolean hero = GsonHelper.getAsBoolean(json, "hero", false);
        boolean evolved = GsonHelper.getAsBoolean(json, "evolved", false);
        boolean shield = GsonHelper.getAsBoolean(json, "shield", false);
        boolean boosted = GsonHelper.getAsBoolean(json, "boosted", false);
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
        return new HealthBarBadgeStyle(
                priority,
                tower,
                hero,
                evolved,
                shield,
                boosted,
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
                textShadow
        );
    }

    private static HealthBarStyle.HealthNumberStyle parseHealthNumber(JsonObject json) {
        boolean show = GsonHelper.getAsBoolean(json, "show", false);
        int color = parseColor(GsonHelper.getAsString(json, "color", "#FFFFFF"), 0xFFFFFFFF);
        boolean shadow = GsonHelper.getAsBoolean(json, "shadow", true);
        float offsetX = GsonHelper.getAsFloat(json, "offsetX", 0.0F);
        float offsetY = GsonHelper.getAsFloat(json, "offsetY", -10.0F);
        return new HealthBarStyle.HealthNumberStyle(show, color, shadow, offsetX, offsetY);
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
}
