package org.liziyowo.mineclash.client.healthbar;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;
import org.liziyowo.mineclash.mixins.CompositeStateAccessor;
import org.liziyowo.mineclash.mixins.FontInvoker;
import org.liziyowo.mineclash.mixins.RenderTypeStateAccessor;
import org.liziyowo.mineclash.mixins.TextureStateAccessor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在 AFTER_LEVEL 阶段用 HUD 着色器绘制原版 MC 字体字形。
 *
 * <p>原版文字着色器依赖 Iris 只在实体渲染循环中更新的 uniform，直接在世界渲染结束后绘制
 * 会不可见。这里读取 MC 字体的 BakedGlyph 与字形贴图，改用与 BakedGlyph 写入顺序匹配的
 * {@code position_color_tex} HUD RenderType 并写入 HUD 专用缓冲区，因此仍然使用原版 MC
 * 字形（默认字体页是 RGBA 彩色贴图），但不依赖原版文字着色器，也不再需要实体阶段回退。</p>
 */
public final class McFontGlyphs {
    private static final Logger LOGGER = LogUtils.getLogger();

    private record Glyph(BakedGlyph baked, GlyphInfo info, ResourceLocation texture) {
    }

    private static final Map<Integer, Glyph> GLYPHS = new ConcurrentHashMap<>();
    private static volatile boolean warned;

    private McFontGlyphs() {
    }

    /** 资源重载后字体页面会被重建，缓存的 BakedGlyph 不再有效。 */
    public static void clear() {
        GLYPHS.clear();
    }

    public static float width(String text, boolean bold) {
        Font font = Minecraft.getInstance().font;
        try {
            float total = 0.0F;
            for (int i = 0; i < text.length(); i++) {
                Glyph glyph = glyph(text.charAt(i));
                total += glyph.info().getAdvance(bold);
            }
            return Mth.ceil(total);
        } catch (RuntimeException exception) {
            warn(exception);
            return font.width(component(text, bold));
        }
    }

    public static void draw(
            MultiBufferSource buffer,
            Matrix4f matrix,
            String text,
            float x,
            float y,
            int color,
            boolean bold,
            boolean dropShadow
    ) {
        try {
            List<Glyph> glyphs = new ArrayList<>(text.length());
            for (int i = 0; i < text.length(); i++) {
                glyphs.add(glyph(text.charAt(i)));
            }
            if (dropShadow) {
                drawPass(buffer, matrix, glyphs, x, y, dimColor(color), bold, true);
            }
            drawPass(buffer, matrix, glyphs, x, y, color, bold, false);
        } catch (RuntimeException exception) {
            warn(exception);
            drawVanilla(buffer, matrix, text, x, y, color, bold, dropShadow);
        }
    }

    private static void drawPass(
            MultiBufferSource buffer,
            Matrix4f matrix,
            List<Glyph> glyphs,
            float x,
            float y,
            int color,
            boolean bold,
            boolean shadowPass
    ) {
        float red = (color >> 16 & 255) / 255.0F;
        float green = (color >> 8 & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;
        float alpha = (color >> 24 & 255) / 255.0F;
        float cursor = x;
        for (Glyph glyph : glyphs) {
            float offset = shadowPass ? glyph.info().getShadowOffset() : 0.0F;
            float boldOffset = bold ? glyph.info().getBoldOffset() : 0.0F;
            VertexConsumer consumer = buffer.getBuffer(
                    MineClashRenderTypes.glyph(glyph.texture()));
            glyph.baked().render(false, cursor + offset, y + offset, matrix, consumer,
                    red, green, blue, alpha, LightTexture.FULL_BRIGHT);
            if (bold) {
                glyph.baked().render(false, cursor + offset + boldOffset, y + offset, matrix, consumer,
                        red, green, blue, alpha, LightTexture.FULL_BRIGHT);
            }
            cursor += glyph.info().getAdvance(bold);
        }
    }

    private static Glyph glyph(int codePoint) {
        return GLYPHS.computeIfAbsent(codePoint, McFontGlyphs::loadGlyph);
    }

    private static Glyph loadGlyph(int codePoint) {
        Font font = Minecraft.getInstance().font;
        FontSet fontSet = ((FontInvoker) font).mineclash$getFontSet(Style.DEFAULT_FONT);
        BakedGlyph baked = fontSet.getGlyph(codePoint);
        GlyphInfo info = fontSet.getGlyphInfo(codePoint, false);
        RenderType renderType = baked.renderType(Font.DisplayMode.SEE_THROUGH);
        RenderType.CompositeState state = ((RenderTypeStateAccessor) renderType).mineclash$getState();
        RenderStateShard.EmptyTextureStateShard textureState =
                ((CompositeStateAccessor) (Object) state).mineclash$getTextureState();
        if (!(textureState instanceof RenderStateShard.TextureStateShard shard)) {
            throw new IllegalStateException("font glyph render type has no texture state");
        }
        ResourceLocation texture = ((TextureStateAccessor) shard).mineclash$getTexture()
                .orElseThrow(() -> new IllegalStateException("font glyph texture is empty"));
        return new Glyph(baked, info, texture);
    }

    private static void drawVanilla(
            MultiBufferSource buffer,
            Matrix4f matrix,
            String text,
            float x,
            float y,
            int color,
            boolean bold,
            boolean dropShadow
    ) {
        Minecraft.getInstance().font.drawInBatch(
                component(text, bold),
                x,
                y,
                color,
                dropShadow,
                matrix,
                buffer,
                Font.DisplayMode.SEE_THROUGH,
                0,
                LightTexture.FULL_BRIGHT
        );
    }

    private static Component component(String text, boolean bold) {
        MutableComponent component = Component.literal(text);
        return bold ? component.withStyle(ChatFormatting.BOLD) : component;
    }

    private static int dimColor(int color) {
        int alpha = color >>> 24 & 255;
        int red = (int) ((color >> 16 & 255) * 0.25F);
        int green = (int) ((color >> 8 & 255) * 0.25F);
        int blue = (int) ((color & 255) * 0.25F);
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private static void warn(RuntimeException exception) {
        if (!warned) {
            warned = true;
            LOGGER.error("Failed to render MC font glyphs with custom shader; falling back to vanilla font", exception);
        }
    }
}
