package org.liziyowo.mineclash.client.healthbar;

import org.liziyowo.mineclash.client.healthbar.layer.BadgeTrimLayer;
import org.liziyowo.mineclash.client.healthbar.arena.ArenaBarLayer;
import org.liziyowo.mineclash.client.healthbar.arena.ArenaBadgeLayer;
import org.liziyowo.mineclash.client.healthbar.layer.BadgeBoostLayer;
import org.liziyowo.mineclash.client.healthbar.layer.BadgeTopLayer;
import org.liziyowo.mineclash.client.healthbar.layer.BarFillLayer;
import org.liziyowo.mineclash.client.healthbar.layer.BarTrackLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ExtraBarDamageTrailLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ExtraBarFillLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ExtraBarHitFlashLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ExtraBarTrackLayer;
import org.liziyowo.mineclash.client.healthbar.layer.HealthDamageTrailLayer;
import org.liziyowo.mineclash.client.healthbar.layer.HealthHitFlashLayer;
import org.liziyowo.mineclash.client.healthbar.layer.HealthNumberLayer;
import org.liziyowo.mineclash.client.healthbar.layer.LevelBadgeLayer;
import org.liziyowo.mineclash.client.healthbar.layer.LevelTextLayer;
import org.liziyowo.mineclash.client.healthbar.layer.OverflowDamageTrailLayer;
import org.liziyowo.mineclash.client.healthbar.layer.OverflowDividerLayer;
import org.liziyowo.mineclash.client.healthbar.layer.OverflowFillLayer;
import org.liziyowo.mineclash.client.healthbar.layer.OverflowHitFlashLayer;
import org.liziyowo.mineclash.client.healthbar.layer.SegmentDividerLayer;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 血条图层注册表。
 *
 * <p>内建图层按固定顺序初始化；渲染器会按图层顺序渲染，并在每层结束后强制 flush，
 * 因此图层叠放不再依赖贴图/RenderType 的批处理顺序。其它模组可在客户端初始化阶段调用
 * {@link #registerBarLayer(HealthBarLayer)} / {@link #registerBadgeLayer(HealthBarLayer)}
 * 追加自定义图层。</p>
 */
public final class HealthBarLayerRegistry {
    // 内置图集与资源包分开绘制。二者都使用同一份生命层和动画数据。
    private static final List<HealthBarLayer> BAR_LAYERS = new CopyOnWriteArrayList<>(List.of(
            new ArenaBarLayer(),
            textured(false, new BarTrackLayer(), new BarFillLayer(), new OverflowFillLayer(),
                    new ExtraBarTrackLayer(), new ExtraBarFillLayer(), new HealthDamageTrailLayer(),
                    new OverflowDamageTrailLayer(), new ExtraBarDamageTrailLayer(), new SegmentDividerLayer(),
                    new OverflowDividerLayer(), new HealthHitFlashLayer(), new OverflowHitFlashLayer(),
                    new ExtraBarHitFlashLayer())
    ));
    private static final List<HealthBarLayer> BADGE_LAYERS = new CopyOnWriteArrayList<>(List.of(
            new ArenaBadgeLayer(),
            textured(true, new BadgeBoostLayer(), new LevelBadgeLayer(), new BadgeTrimLayer(), new BadgeTopLayer()),
            new LevelTextLayer(), new HealthNumberLayer()
    ));

    private static HealthBarLayer textured(boolean badge, HealthBarLayer... layers) {
        return context -> {
            if (badge ? context.layout().arenaBadge() : context.layout().arenaBar()) return;
            for (HealthBarLayer layer : layers) layer.render(context);
        };
    }

    private static final List<HealthBarLayer> BAR_LAYER_VIEW = Collections.unmodifiableList(BAR_LAYERS);
    private static final List<HealthBarLayer> BADGE_LAYER_VIEW = Collections.unmodifiableList(BADGE_LAYERS);

    private HealthBarLayerRegistry() {
    }

    /** 追加血条/护盾几何图层（在等级牌与数字之前绘制）。 */
    public static void registerBarLayer(HealthBarLayer layer) {
        BAR_LAYERS.add(Objects.requireNonNull(layer, "layer"));
    }

    /** 追加等级牌/数字图层（在血条几何之后绘制）。 */
    public static void registerBadgeLayer(HealthBarLayer layer) {
        BADGE_LAYERS.add(Objects.requireNonNull(layer, "layer"));
    }

    public static List<HealthBarLayer> barLayers() {
        return BAR_LAYER_VIEW;
    }

    public static List<HealthBarLayer> badgeLayers() {
        return BADGE_LAYER_VIEW;
    }
}
