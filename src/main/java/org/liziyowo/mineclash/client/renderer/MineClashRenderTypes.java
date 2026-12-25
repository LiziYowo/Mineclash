package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.client.healthbar.BadgeBoostRenderer;

import java.util.function.Function;

public final class MineClashRenderTypes extends RenderStateShard {

    private static final ShaderStateShard HEALTH_BAR_SHADER =
            new ShaderStateShard(GameRenderer::getPositionTexColorShader);
    private static final ShaderStateShard BADGE_SILHOUETTE_SHADER =
            new ShaderStateShard(BadgeBoostRenderer::shader);
    private static final ShaderStateShard GLYPH_SHADER =
            new ShaderStateShard(GameRenderer::getPositionColorTexShader);

    /** 血条使用的带贴图渲染类型；每种贴图各缓存一个 RenderType。 */
    private static final Function<ResourceLocation, RenderType> HEALTH_BAR = Util.memoize(texture ->
            RenderType.create(
                    "mineclash_health_bar_" + texture.getNamespace() + "_" + texture.getPath(),
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    786432,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(HEALTH_BAR_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(NO_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)
            ));

    public static RenderType healthBar(ResourceLocation texture) {
        return HEALTH_BAR.apply(texture);
    }

    /**
     * 原版 BakedGlyph 按 Position -> Color -> UV0 写入顶点；这里使用同元素顺序的
     * POSITION_COLOR_TEX，避免 1.20.1 的按元素顺序校验把颜色/UV 写错位。
     */
    private static final Function<ResourceLocation, RenderType> GLYPH = Util.memoize(texture ->
            RenderType.create(
                    "mineclash_glyph_" + texture.getNamespace() + "_" + texture.getPath(),
                    DefaultVertexFormat.POSITION_COLOR_TEX,
                    VertexFormat.Mode.QUADS,
                    4096,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(GLYPH_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(NO_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)
            ));

    public static RenderType glyph(ResourceLocation texture) {
        return GLYPH.apply(texture);
    }

    /** 额外升级等级牌用的纯色剪影，只采样贴图 alpha，用于自动生成贴合任意牌型的金色外框。 */
    private static final Function<ResourceLocation, RenderType> BADGE_SILHOUETTE = Util.memoize(texture ->
            RenderType.create(
                    "mineclash_badge_silhouette_" + texture.getNamespace() + "_" + texture.getPath(),
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    4096,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(BADGE_SILHOUETTE_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(NO_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)
            ));

    public static RenderType badgeSilhouette(ResourceLocation texture) {
        return BADGE_SILHOUETTE.apply(texture);
    }

    /**
     * 状态罩色（狂暴紫 / 冰冻蓝）共用的半透明渲染类型：沿用原版实体半透明着色器，但只写颜色、
     * 不写深度（{@code LEQUAL} + {@code COLOR_WRITE}），避免与本体 z-fighting 闪烁。
     *
     * <p>关键在于贴图随实体走：用模型/实体的自身贴图而非纯白，于是本该透明的部位
     * （盔甲层、第二层皮肤、半透贴图）按贴图 alpha 自然不渲染，不会被罩色染上颜色。
     * 颜色与不透明度由顶点色 ARGB 决定（乘在贴图之上）。</p>
     */
    private static final Function<ResourceLocation, RenderType> TINT_SHELL = Util.memoize(texture ->
            RenderType.create(
                    "mineclash_tint_shell",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setLightmapState(LIGHTMAP)
                            .setOverlayState(OVERLAY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)
            ));

    public static RenderType tintShell(ResourceLocation texture) {
        return TINT_SHELL.apply(texture);
    }

    public static final RenderType ICE_RENDER_TYPE = RenderType.create(
            "mineclash_frozen_ice",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(FrozenOverlay.ICE_TEXTURE, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static final RenderType ZAP_ARC = RenderType.create(
            "mineclash_zap_arc",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static final RenderType ZAP_IMPACT = RenderType.create(
            "mineclash_zap_impact",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            8192,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static final RenderType SHOCKWAVE = RenderType.create(
            "mineclash_shockwave",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    private static final Function<ResourceLocation, RenderType> GLOW_LAYER = Util.memoize(texture ->
            RenderType.create(
                    "mineclash_glow_layer",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setLightmapState(LIGHTMAP)
                            .setOverlayState(OVERLAY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)
            ));

    public static RenderType glowLayer(ResourceLocation texture) {
        return GLOW_LAYER.apply(texture);
    }

    private MineClashRenderTypes(String name, Runnable setup, Runnable teardown) {
        super(name, setup, teardown);
    }
}
