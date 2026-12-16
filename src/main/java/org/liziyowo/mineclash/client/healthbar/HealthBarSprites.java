package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 血条 HUD 的统一图集。
 *
 * <p>所有血条、护盾、等级牌、进化标记和数字都来自同一张图集，因此可以共用同一个
 * RenderType，顶点提交顺序就是最终叠放顺序，不再受多贴图批次切换影响。</p>
 */
public final class HealthBarSprites {
    public static final ResourceLocation ATLAS = MineClash.prefix("textures/gui/healthbar/atlas.png");
    public static final int ATLAS_WIDTH = 128;
    public static final int ATLAS_HEIGHT = 64;

    public record Sprite(String name, int x, int y, int width, int height) {
        public Sprite {
            Objects.requireNonNull(name, "name");
            if (x < 0 || y < 0 || width <= 0 || height <= 0
                    || x + width > ATLAS_WIDTH || y + height > ATLAS_HEIGHT) {
                throw new IllegalArgumentException("sprite outside health bar atlas: " + name);
            }
        }

        public float u0() {
            return x / (float) ATLAS_WIDTH;
        }

        public float v0() {
            return y / (float) ATLAS_HEIGHT;
        }

        public float u1() {
            return (x + width) / (float) ATLAS_WIDTH;
        }

        public float v1() {
            return (y + height) / (float) ATLAS_HEIGHT;
        }
    }

    public static final Sprite TRACK = new Sprite("track", 0, 0, 16, 6);
    public static final Sprite FILL = new Sprite("fill", 20, 0, 8, 8);
    public static final Sprite TRACK_EVOLVED = new Sprite("track_evolved", 32, 0, 16, 6);
    public static final Sprite DIVIDER = new Sprite("divider", 52, 0, 3, 8);
    public static final Sprite BADGE = new Sprite("badge", 0, 16, 16, 16);
    public static final Sprite BADGE_EVOLVED = new Sprite("badge_evolved", 20, 16, 16, 16);
    public static final Sprite TOWER_BADGE = new Sprite("tower_badge", 40, 16, 24, 21);
    public static final Sprite EVOLUTION_MARKER = new Sprite("evolution_marker", 0, 40, 10, 10);
    public static final Sprite DIGITS = new Sprite("digits", 0, 52, 70, 9);

    private static final Map<String, Sprite> BY_NAME = new HashMap<>();

    static {
        register(TRACK, FILL, TRACK_EVOLVED, DIVIDER, BADGE, BADGE_EVOLVED,
                TOWER_BADGE, EVOLUTION_MARKER, DIGITS);
    }

    private HealthBarSprites() {
    }

    private static void register(Sprite... sprites) {
        for (Sprite sprite : sprites) {
            BY_NAME.put(sprite.name(), sprite);
        }
    }

    /** 按样式中的 sprite 名查图集区域；未知返回 null。 */
    public static Sprite byName(String name) {
        return name == null ? null : BY_NAME.get(name);
    }
}
