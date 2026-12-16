package org.liziyowo.mineclash.client.healthbar;

import org.liziyowo.mineclash.client.healthbar.layer.BarFillLayer;
import org.liziyowo.mineclash.client.healthbar.layer.BarTrackLayer;
import org.liziyowo.mineclash.client.healthbar.layer.DamageTrailLayer;
import org.liziyowo.mineclash.client.healthbar.layer.EvolutionMarkerLayer;
import org.liziyowo.mineclash.client.healthbar.layer.HealthNumberLayer;
import org.liziyowo.mineclash.client.healthbar.layer.HitFlashLayer;
import org.liziyowo.mineclash.client.healthbar.layer.LevelBadgeLayer;
import org.liziyowo.mineclash.client.healthbar.layer.SegmentDividerLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ShieldBarLayer;
import org.liziyowo.mineclash.client.healthbar.layer.ShieldBreakLayer;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 血条图层注册表。
 *
 * <p>内置图层按固定顺序初始化；其它模组可以在客户端初始化阶段调用
 * {@link #registerBarLayer(HealthBarLayer)} / {@link #registerBadgeLayer(HealthBarLayer)}
 * 追加自定义图层，例如充能条、Boss 阶段条或复活条。</p>
 */
public final class HealthBarLayerRegistry {
    private static final List<HealthBarLayer> BAR_LAYERS = new CopyOnWriteArrayList<>(List.of(
            new BarTrackLayer(),
            new BarFillLayer(),
            new ShieldBarLayer(),
            new DamageTrailLayer(),
            new ShieldBreakLayer(),
            new SegmentDividerLayer(),
            new HitFlashLayer()
    ));
    private static final List<HealthBarLayer> BADGE_LAYERS = new CopyOnWriteArrayList<>(List.of(
            new LevelBadgeLayer(),
            new EvolutionMarkerLayer(),
            new HealthNumberLayer()
    ));
    private static final List<HealthBarLayer> BAR_LAYER_VIEW = Collections.unmodifiableList(BAR_LAYERS);
    private static final List<HealthBarLayer> BADGE_LAYER_VIEW = Collections.unmodifiableList(BADGE_LAYERS);

    private HealthBarLayerRegistry() {
    }

    /** 追加在血条几何阶段（AFTER_TRANSLUCENT_BLOCKS）渲染的图层。 */
    public static void registerBarLayer(HealthBarLayer layer) {
        BAR_LAYERS.add(Objects.requireNonNull(layer, "layer"));
    }

    /** 追加在实体渲染阶段（等级牌/文字阶段）渲染的图层。 */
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
