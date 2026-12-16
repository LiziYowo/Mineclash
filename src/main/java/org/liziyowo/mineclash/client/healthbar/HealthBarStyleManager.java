package org.liziyowo.mineclash.client.healthbar;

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
 * 血条样式注册表：加载 {@code healthbar/styles} 下的 JSON，并按优先级/生命值档位提供查询。
 */
public final class HealthBarStyleManager {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile List<HealthBarStyle> barStyles = List.of(HealthBarStyle.DEFAULT);
    private static volatile List<ShieldBarStyle> shieldStyles = List.of(ShieldBarStyle.DEFAULT);
    private static volatile Map<ResourceLocation, HealthBarStyle> barStylesById = Map.of();
    private static volatile Map<ResourceLocation, ShieldBarStyle> shieldStylesById = Map.of();

    private HealthBarStyleManager() {
    }

    public static List<HealthBarStyle> barStyles() {
        return barStyles;
    }

    public static List<ShieldBarStyle> shieldStyles() {
        return shieldStyles;
    }

    public static HealthBarStyle barStyle(ResourceLocation id) {
        return barStylesById.get(id);
    }

    public static ShieldBarStyle shieldStyle(ResourceLocation id) {
        return shieldStylesById.get(id);
    }

    public static void replace(Map<ResourceLocation, JsonElement> data) {
        List<HealthBarStyle> bars = new ArrayList<>();
        List<ShieldBarStyle> shields = new ArrayList<>();
        Map<ResourceLocation, HealthBarStyle> barsById = new HashMap<>();
        Map<ResourceLocation, ShieldBarStyle> shieldsById = new HashMap<>();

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
                        bars.add(style);
                        barsById.put(entry.getKey(), style);
                    }
                    case "shield" -> {
                        ShieldBarStyle style = parseShieldStyle(json);
                        shields.add(style);
                        shieldsById.put(entry.getKey(), style);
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

        barStyles = bars.isEmpty() ? List.of(HealthBarStyle.DEFAULT) : List.copyOf(bars);
        shieldStyles = shields.isEmpty() ? List.of(ShieldBarStyle.DEFAULT) : List.copyOf(shields);
        barStylesById = barsById.isEmpty() ? Map.of() : Map.copyOf(barsById);
        shieldStylesById = shieldsById.isEmpty() ? Map.of() : Map.copyOf(shieldsById);
        LOGGER.info("Loaded {} health bar styles and {} shield styles", barStyles.size(), shieldStyles.size());
    }

    private static HealthBarStyle parseBarStyle(JsonObject json) {
        int priority = GsonHelper.getAsInt(json, "priority", 0);
        boolean tower = GsonHelper.getAsBoolean(json, "tower", false);
        boolean evolved = GsonHelper.getAsBoolean(json, "evolved", false);
        float minMaxHealth = GsonHelper.getAsFloat(json, "minMaxHealth", 0.0F);
        float width = GsonHelper.getAsFloat(json, "width");
        float barHeight = GsonHelper.getAsFloat(json, "barHeight", 6.0F);
        float fillInset = GsonHelper.getAsFloat(json, "fillInset", 1.0F);
        boolean showAsShield = GsonHelper.getAsBoolean(json, "showAsShield", false);
        int segments = GsonHelper.getAsInt(json, "segments", 1);
        HealthBarSprites.Sprite track = parseSprite(json, "trackSprite", "trackTexture", HealthBarSprites.TRACK);
        HealthBarSprites.Sprite fill = parseSprite(json, "fillSprite", "fillTexture", HealthBarSprites.FILL);
        HealthBarSprites.Sprite divider = parseSprite(json, "dividerSprite", "dividerTexture",
                HealthBarSprites.DIVIDER);
        HealthBarStyle.Slice barSlice = parseSlice(GsonHelper.getAsJsonObject(json, "barSlice"));
        HealthBarStyle.BadgeStyle badge = parseBadge(GsonHelper.getAsJsonObject(json, "badge"));
        JsonObject healthNumberJson = json.has("healthNumber")
                ? GsonHelper.getAsJsonObject(json, "healthNumber")
                : new JsonObject();
        HealthBarStyle.HealthNumberStyle healthNumber = parseHealthNumber(healthNumberJson);
        HealthBarStyle.EvolutionMarkerStyle evolutionMarker = json.has("evolutionMarker")
                ? parseEvolutionMarker(GsonHelper.getAsJsonObject(json, "evolutionMarker"))
                : HealthBarStyle.DEFAULT_MARKER;
        boolean showWhenFull = GsonHelper.getAsBoolean(json, "showWhenFull", false);
        return new HealthBarStyle(
                priority,
                tower,
                evolved,
                minMaxHealth,
                width,
                barHeight,
                fillInset,
                showAsShield,
                segments,
                track,
                fill,
                divider,
                barSlice,
                badge,
                healthNumber,
                evolutionMarker,
                showWhenFull
        );
    }

    private static HealthBarStyle.BadgeStyle parseBadge(JsonObject json) {
        HealthBarSprites.Sprite sprite = parseSprite(json, "sprite", "texture", HealthBarSprites.BADGE);
        HealthBarStyle.Slice slice = parseSlice(GsonHelper.getAsJsonObject(json, "slice"));
        float padding = GsonHelper.getAsFloat(json, "padding", 3.0F);
        float gap = GsonHelper.getAsFloat(json, "gap", 1.0F);
        float minWidth = GsonHelper.getAsFloat(json, "minWidth", 0.0F);
        String mode = GsonHelper.getAsString(json, "colorMode", "team").toLowerCase(Locale.ROOT);
        HealthBarStyle.BadgeColorMode colorMode = switch (mode) {
            case "team" -> HealthBarStyle.BadgeColorMode.TEAM;
            case "fixed" -> HealthBarStyle.BadgeColorMode.FIXED;
            default -> throw new IllegalArgumentException("unknown badge colorMode '" + mode + "'");
        };
        int color = parseColor(GsonHelper.getAsString(json, "color", "#FFFFFF"), 0xFFFFFFFF);
        int textColor = parseColor(GsonHelper.getAsString(json, "textColor", "#FFFFFF"), 0xFFFFFFFF);
        boolean textShadow = GsonHelper.getAsBoolean(json, "textShadow", true);
        return new HealthBarStyle.BadgeStyle(
                sprite, slice, padding, gap, minWidth, colorMode, color, textColor, textShadow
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

    private static HealthBarStyle.EvolutionMarkerStyle parseEvolutionMarker(JsonObject json) {
        HealthBarSprites.Sprite sprite = parseSprite(json, "sprite", "texture",
                HealthBarSprites.EVOLUTION_MARKER);
        float width = GsonHelper.getAsFloat(json, "width");
        float height = GsonHelper.getAsFloat(json, "height");
        float offsetX = GsonHelper.getAsFloat(json, "offsetX", 0.0F);
        float offsetY = GsonHelper.getAsFloat(json, "offsetY", 0.0F);
        return new HealthBarStyle.EvolutionMarkerStyle(sprite, width, height, offsetX, offsetY);
    }

    private static ShieldBarStyle parseShieldStyle(JsonObject json) {
        int priority = GsonHelper.getAsInt(json, "priority", 0);
        boolean evolved = GsonHelper.getAsBoolean(json, "evolved", false);
        float height = GsonHelper.getAsFloat(json, "height", 5.0F);
        float gap = GsonHelper.getAsFloat(json, "gap", 1.0F);
        float fillInset = GsonHelper.getAsFloat(json, "fillInset", 1.0F);
        HealthBarSprites.Sprite track = parseSprite(json, "trackSprite", "trackTexture", HealthBarSprites.TRACK);
        HealthBarSprites.Sprite fill = parseSprite(json, "fillSprite", "fillTexture", HealthBarSprites.FILL);
        HealthBarStyle.Slice slice = parseSlice(GsonHelper.getAsJsonObject(json, "slice"));
        return new ShieldBarStyle(priority, evolved, height, gap, fillInset, track, fill, slice);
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

    private static HealthBarSprites.Sprite parseSprite(JsonObject json, String spriteKey, String legacyKey,
                                                       HealthBarSprites.Sprite fallback) {
        String raw = null;
        if (json.has(spriteKey)) {
            raw = GsonHelper.getAsString(json, spriteKey);
        } else if (json.has(legacyKey)) {
            raw = GsonHelper.getAsString(json, legacyKey);
        }
        if (raw == null) {
            if (fallback != null) {
                return fallback;
            }
            throw new IllegalArgumentException("missing health bar sprite '" + spriteKey + "'");
        }
        String name = normalizeSpriteName(raw);
        HealthBarSprites.Sprite sprite = HealthBarSprites.byName(name);
        if (sprite == null) {
            throw new IllegalArgumentException("unknown health bar sprite '" + raw + "'");
        }
        return sprite;
    }

    private static String normalizeSpriteName(String raw) {
        String name = raw.trim().toLowerCase(Locale.ROOT);
        int colon = name.lastIndexOf(':');
        if (colon >= 0) {
            name = name.substring(colon + 1);
        }
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.endsWith(".png")) {
            name = name.substring(0, name.length() - 4);
        }
        return name;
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
            // 落到下面的警告并保留 fallback
        }
        LOGGER.warn("Invalid health bar color '{}', using fallback", value);
        return fallback;
    }
}
