package org.liziyowo.mineclash;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 模组配置。
 *
 * <p>血条相关选项均为客户端配置（渲染相关，各客户端独立生效），
 * 在 {@code MineClash} 构造函数中通过
 * {@code modContainer.registerConfig(ModConfig.Type.CLIENT, CRConfig.CLIENT_SPEC)} 注册。</p>
 */
public class CRConfig {

    private static final ForgeConfigSpec.Builder CLIENT_BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue ENABLE_HEALTH_DISPLAY = CLIENT_BUILDER
            .comment(
                    "Master switch of the overhead HUD for mobs."
            )
            .define("enableHealthDisplay", true);

    public static final ForgeConfigSpec.BooleanValue ENABLE_HEALTH_BAR = CLIENT_BUILDER
            .comment("Whether to render the health bar.")
            .define("enableHealthBar", true);

    public static final ForgeConfigSpec.BooleanValue ENABLE_LEVEL_BADGE = CLIENT_BUILDER
            .comment("Whether to render the level badge.")
            .define("enableLevelBadge", true);

    public static final ForgeConfigSpec.BooleanValue ALWAYS_RENDER_HEALTH_BAR = CLIENT_BUILDER
            .comment("Always show the health bar.",
                    "When false, the bar is only rendered when the entity is damaged.")
            .define("alwaysRenderHealthBar", false);

    public static final ForgeConfigSpec.BooleanValue ALWAYS_RENDER_LEVEL = CLIENT_BUILDER
            .comment("Always show the level badge.",
                    "When false, the badge is only shown when the entity's level is above 1.")
            .define("alwaysRenderLevel", true);

    public static final ForgeConfigSpec.BooleanValue USE_TEAM_COLOR_FOR_BAR = CLIENT_BUILDER
            .comment("Use the entity's team color for the health bar.",
                    "When true,the bar will use the entity's team color.")
            .define("barsFollowTeamColor", true);

    public static final ForgeConfigSpec.IntValue HUD_RENDER_DISTANCE = CLIENT_BUILDER
            .comment("Maximum distance in blocks at which the overhead HUD is rendered.")
            .defineInRange("hudRenderDistance", 32, 1, 512);

    static final ForgeConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();
}
