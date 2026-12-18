package org.liziyowo.mineclash.client.healthbar;

import org.liziyowo.mineclash.client.healthbar.layer.BadgeLayers;
import org.liziyowo.mineclash.client.healthbar.layer.BarLayers;
import org.liziyowo.mineclash.client.healthbar.layer.StackedBarLayers;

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
 *
 * <p>内置图层的实现按用途集中在三个文件中：{@link BarLayers} 负责主血条和右侧溢出段，
 * {@link StackedBarLayers} 负责堆叠在主血条上方的附加生命层条，{@link BadgeLayers}
 * 负责等级牌与生命值数字。新增内置图层时优先扩展对应分组，而不是再新增一个单类文件。</p>
 */
public final class HealthBarLayerRegistry {
    private static final List<HealthBarLayer> BAR_LAYERS = new CopyOnWriteArrayList<>(List.of(
            new BarLayers.Track(),
            new BarLayers.Fill(),
            new StackedBarLayers.Track(),
            new StackedBarLayers.Fill(),
            new BarLayers.Trail(),
            new StackedBarLayers.Trail(),
            new BarLayers.SegmentDivider(),
            new BarLayers.ExcessDivider(),
            new BarLayers.HitFlash(),
            new StackedBarLayers.HitFlash()
    ));
    private static final List<HealthBarLayer> BADGE_LAYERS = new CopyOnWriteArrayList<>(List.of(
            new BadgeLayers.Boost(),
            new BadgeLayers.Badge(),
            new BadgeLayers.Trim(),
            new BadgeLayers.Top(),
            new BadgeLayers.Text(),
            new BadgeLayers.HealthNumber()
    ));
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
