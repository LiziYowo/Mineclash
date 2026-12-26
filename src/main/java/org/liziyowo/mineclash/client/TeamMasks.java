// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.api.TeamColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Neutral cutouts compiled once per resource reload, shared by every team.
 * Source palette indices are exact, never a global blue/hue test. A resource
 * pack can provide its own neutral PNG under textures/team/<namespace>/.
 */
public final class TeamMasks {
    private static final Map<ResourceLocation, ResourceLocation> MASKS = new HashMap<>();
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();

    private TeamMasks() {}
    public static ResourceLocation maskFor(ResourceLocation source) { return MASKS.get(source); }
    public static int color(ResourceLocation source, int color) {
        return color < 0 ? MineClashPaint.defaultTrim(source) : color;
    }

    /** Keep the darkest pigments readable, without turning shadows flat black. */
    public static int pigment(int rgb) {
        int max = Math.max(rgb >>> 16 & 255, Math.max(rgb >>> 8 & 255, rgb & 255));
        // Model a small neutral reflection near black without clamping every dark grey to one shade.
        int ambient = Math.max(0, 22 - max / 4);
        return 0xff000000 | (rgb + ambient * 0x010101);
    }

    public static void reload(ResourceManager resources) {
        // A pack can switch between authored masks and generated masks under the same identifier.
        var textures = Minecraft.getInstance().getTextureManager();
        MASKS.values().forEach(textures::release);
        MASKS.clear();
        if (!TeamColors.shared()) MineClashPaint.bake(new Bake(resources));
    }

    static final class Bake {
        private final ResourceManager resources;
        Bake(ResourceManager resources) { this.resources = resources; }

        // '/' separates the original value ramps. Later ramps are deliberately darker.
        void mask(String kind, ResourceLocation source, String groups) {
            mask(kind, source, groups, null);
        }

        @FunctionalInterface
        interface Region { boolean includes(int x, int y, int w, int h); }

        void mask(String kind, ResourceLocation source, String groups, Region region) {
            var target = path(source.getNamespace(), kind);
            if (authored(target)) {
                MASKS.put(source, target);
                return;
            }
            var resource = resources.getResource(source);
            if (resource.isEmpty()) return;
            var palette = new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();
            int ramp = 0;
            for (String group : groups.split("/")) {
                String[] ink = group.split(" ");
                int high = ramp == 0 ? 255 : ramp == 1 ? 163 : 98;
                int low = ramp == 0 ? 68 : ramp == 1 ? 32 : 20;
                for (int i = 0; i < ink.length; i++) {
                    // A flat swatch may share the sheet with an unrelated ramp (e.g. banner vs inlay).
                    // An optional ":brightness" pins that swatch instead of using its ramp position.
                    String swatch = ink[i];
                    int split = swatch.indexOf(':');
                    int index = Integer.parseInt(split < 0 ? swatch : swatch.substring(0, split), 16);
                    int value = split >= 0 ? Integer.parseInt(swatch.substring(split + 1))
                            : ink.length == 1 ? high : low + (high - low) * i / (ink.length - 1);
                    if (value < 1 || value > 255) throw new IllegalArgumentException("Invalid brightness: " + swatch);
                    palette.put(Integer.reverseBytes(index) >>> 8, value);
                }
                ramp++;
            }
            try (var stream = resource.get().open(); var image = NativeImage.read(stream)) {
                int width = image.getWidth(), height = image.getHeight();
                NativeImage mask = new NativeImage(width, height, true);
                int covered = 0;
                for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
                    if (region != null && !region.includes(x, y, width, height)) continue;
                    int abgr = image.getPixelRGBA(x,y);
                    int value = palette.get(abgr & 0xffffff);
                    if (value == 0 || abgr >>> 24 == 0) continue;
                    mask.setPixelRGBA(x, y, (abgr & 0xff000000) | value * 0x010101);
                    covered++;
                }
                if (covered == 0) { mask.close(); return; }
                upload(target, mask);
                MASKS.put(source, target);
            } catch (IOException ex) {
                LOG.warn("Unable to read team material {}", source, ex);
            }
        }

        private static ResourceLocation path(String namespace, String name) {
            return MineClash.prefix("textures/team/" + namespace + "/" + name + ".png");
        }
        // Keep the same dynamic texture lifecycle for authored masks. Otherwise
        // TextureManager reopens the previous pack's PNG while it is being disabled.
        private boolean authored(ResourceLocation target) {
            var asset = resources.getResource(target);
            if (asset.isEmpty()) return false;
            try (var stream = asset.get().open()) {
                upload(target, NativeImage.read(stream));
                return true;
            } catch (IOException ex) {
                LOG.warn("Cannot read team mask {}, using the built-in palette", target, ex);
                return false;
            }
        }
        private static void upload(ResourceLocation target, NativeImage mask) {
            Minecraft.getInstance().getTextureManager().register(target, new DynamicTexture(mask));
        }
    }
}
