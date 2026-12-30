package org.liziyowo.mineclash;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 模组配置。
 *
 * <p>血条相关选项均为客户端配置（渲染相关，各客户端独立生效），
 * 在 {@code MineClash} 构造函数中通过
 * {@code modContainer.registerConfig(ModConfig.Type.CLIENT, CRConfig.CLIENT_SPEC)} 注册。</p>
 */
public class CRConfig {

    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_HEALTH_DISPLAY = CLIENT_BUILDER
            .comment(
                    "Master switch of the overhead HUD for mobs."
            )
            .define("enableHealthDisplay", true);

    public static final ModConfigSpec.BooleanValue ENABLE_HEALTH_BAR = CLIENT_BUILDER
            .comment("Whether to render the health bar.")
            .define("enableHealthBar", true);

    public static final ModConfigSpec.BooleanValue ENABLE_LEVEL_BADGE = CLIENT_BUILDER
            .comment("Whether to render the level badge.")
            .define("enableLevelBadge", true);

    public static final ModConfigSpec.BooleanValue ALWAYS_RENDER_HEALTH_BAR = CLIENT_BUILDER
            .comment("Always show the health bar.",
                    "When false, the bar is only rendered when the entity is damaged.")
            .define("alwaysRenderHealthBar", false);

    public static final ModConfigSpec.BooleanValue ALWAYS_RENDER_LEVEL = CLIENT_BUILDER
            .comment("Always show the level badge.",
                    "When false, the badge is only shown when the entity's level is above 1.")
            .define("alwaysRenderLevel", true);

    public static final ModConfigSpec.BooleanValue USE_TEAM_COLOR_FOR_BAR = CLIENT_BUILDER
            .comment("Use the entity's team color for the health bar.",
                    "When true,the bar will use the entity's team color.")
            .define("barsFollowTeamColor", true);

    public static final ModConfigSpec.IntValue HUD_RENDER_DISTANCE = CLIENT_BUILDER
            .comment("Maximum distance in blocks at which the overhead HUD is rendered.")
            .defineInRange("hudRenderDistance", 32, 1, 512);

    public static final ModConfigSpec.DoubleValue HAND_SCALE = CLIENT_BUILDER
            .comment("Scale of the compact hand and its meters relative to automatic sizing.",
                    "The vanilla hotbar, collection and first-person models keep their own size.")
            .defineInRange("handScale", 1.0D, 0.70D, 1.30D);

    static final ModConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();
}
