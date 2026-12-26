// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.client;

import net.minecraft.resources.ResourceLocation;

/** Uniform palette ramps. Shared colours are restricted to the indicated UV islands. */
final class MineClashPaint {
    private MineClashPaint() {}

    static void bake(TeamMasks.Bake b) {
        // Uniforms and crests only. The irises, steel rims, wood, gold and
        // glow-mask palettes never participate in the colour transfer.
        String plume = "264670 284978 2c4f80 2b5682 3082ce 3c89d1 468bcb 56a5e1";
        String coat = "18598f 135b97 1c5e95 1d629f 2569a6 266aa7 276ba7";
        skin(b, "guard", plume);
        skin(b, "royal_recruits", plume + "/" + coat + "/214545 214d4c 224a4a 234b4d 244f52 245358 255557 275e61");
        skin(b, "evolved_royal_recruits", plume + "/" + coat);
        skin(b, "evolved_barbarian", "0d4a72 166296");
        skin(b, "bomber", "0f4263 0c487c 0f527c 0c5380 115580 105987 175f8c 13618d 15638e 14638f"
                + " 18648d 156795 2176a6 2078aa 2a79a5 257fb3 2081b8 2e88ba 318ec2");
        skin(b, "evolved_bomber", "2f39d1 2f49d1 2f59d1 3256db");
        skin(b, "general_gerry", "0c187a 101c81 162284 1c2b7a 14209a 14239a 142a9a 172eab"
                + " 1c3f7a 1b35be 113f8c 14469a 174eab 2056b1 1b58be 1a5ed0");
        skin(b, "heroic_mini_pekka", "052e9e 0e3bb9 1331bd 1839d1 1e4ed3 205ede 2170ec 2c7dfc");
        // The two horn islands and wrist spikes share colours with the eye.
        for (String name : new String[]{"mini_pekka", "super_mini_pekka"}) {
            b.mask(name, source(name), "4aa0fb 68baff 7beef8 d8fcff", (x, y, w, h) -> {
                int u = x * 128 / w, v = y * 128 / h;
                return u < 10 && v >= 5 && v < 11 || u >= 13 && u < 21 && v >= 6 && v < 13
                        || u >= 18 && u < 28 && v < 4;
            });
        }
        // The stock mesh stores the crest and sash under head_red and UpBody_red.
        // The same material has a blue underside. Neither eyelids nor iron are included.
        for (String name : new String[]{"mega_knight", "evolved_mega_knight"}) {
            b.mask(name, source(name), "551111 2d5273 862c2c a03b3b c65050", (x, y, w, h) -> {
                // A separate 2 x 2 island reuses two of those swatches on Head.
                int u = x * 256 / w, v = y * 256 / h;
                return u < 77 || u >= 79 || v < 21 || v >= 23;
            });
        }
        skin(b, "golem", "295be3 306be9 387ff0 46a1fd 4eb1f6 5bd1f9 68f0f7");
        for (int i=0; i<3; i++) {
            skin(b, "three_musketeers_" + i, "262b95 2a2995 2b309a 3144a3 385fb3 4284be"
                    + "/26245e 2e366c 373488 3e367d 433d98 4037a2 4e45ac 6052a3 6e5eb8 8a6cc4");
        }
        skin(b, "zappies", "2a2995 3144a3 385fb3 4278be");
        // The stock tower has a warm banner and a sky-blue inlay; both
        // mark ownership. The gemstones and the grey stone courses stay intact.
        b.mask("crown_tower", source("crown_tower"), "ef5350:224 5bbcf4:161 7bd4ff:255",
                (x, y, w, h) -> {
                    int u = x * 256 / w, v = y * 256 / h;
                    return !(u >= 226 && u < 228 && v >= 217 && v < 223
                            || u >= 229 && u < 231 && v >= 178 && v < 185);
                });
    }

    // These stock skins have *red* trim baked in. Use the native blue team swatch
    // when not assigned, while leaving all genuinely blue-side skins unmodified.
    static int defaultTrim(ResourceLocation texture) {
        if (!texture.getNamespace().equals("mineclash")) return -1;
        return switch (texture.getPath()) {
            case "textures/entity/mega_knight.png", "textures/entity/evolved_mega_knight.png",
                    "textures/entity/crown_tower.png" -> net.minecraft.ChatFormatting.BLUE.getColor();
            default -> -1;
        };
    }

    private static void skin(TeamMasks.Bake b, String name, String ramps) {
        b.mask(name, source(name), ramps);
    }

    private static ResourceLocation source(String name) {
        return ResourceLocation.fromNamespaceAndPath("mineclash","textures/entity/" + name + ".png");
    }
}
