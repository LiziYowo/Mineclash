package org.liziyowo.mineclash.client.healthbar;

import com.google.common.collect.MapMaker;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerHost;
import org.liziyowo.mineclash.entity.health.HealthLayerType;
import org.liziyowo.mineclash.entity.mob.Pekka;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 按对象身份保存弱键，跨世界复用同一实体编号也不会共享动画。 */
public final class HealthBarAnimation {
    private static final Map<LivingEntity, BarMotion> STATES = new MapMaker().weakKeys().makeMap();

    private HealthBarAnimation() {}

    static BarMotion.Frame sample(LivingEntity entity, float healthRatio, List<HealthLayer> layers,
                                  float maxHealth, float partialTick) {
        var motion = STATES.computeIfAbsent(entity, ignored -> new BarMotion());
        List<BarMotion.Input> inputs = layers.isEmpty() ? List.of() : new ArrayList<>(layers.size());
        for (HealthLayer layer : layers) {
            float capacity = entity instanceof HealthLayerHost host ? host.layerCapacity(layer) : 0;
            // 右侧溢出段按主血条的刻度延长。独立盾槽则以自身容量为满格。
            float max = layer.type() == HealthLayerType.SHIELD && capacity > 0 ? capacity : maxHealth;
            inputs.add(new BarMotion.Input(layer.type(), max > 0 ? layer.amount() / max : 0, layer.isHudVisible()));
        }
        return motion.advance((double) entity.tickCount + partialTick, healthRatio, inputs, entity.getHealth(),
                entity instanceof Pekka pekka && pekka.evolved());
    }

    /** 保留原有附属读取快照的入口。 */
    public static Snapshot update(LivingEntity entity, float healthRatio, List<HealthLayer> layers, float maxHealth) {
        var frame = sample(entity, healthRatio, layers, maxHealth, 0);
        var snapshots = frame.layers().stream().map(layer -> new LayerSnapshot(layer.type(), layer.ratio(),
                layer.trail(), layer.hudVisible(), layer.visible(), layer.hit())).toList();
        return new Snapshot(frame.health(), frame.trail(), snapshots, frame.hit());
    }

    public record Snapshot(float healthRatio, float healthTrail, List<LayerSnapshot> layers, float healthHitFlash) {}
    public record LayerSnapshot(HealthLayerType type, float ratio, float trail,
                                boolean hudVisible, boolean visible, float hitFlash) {}
}
