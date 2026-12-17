package org.liziyowo.mineclash.client.healthbar;

import com.google.common.collect.MapMaker;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.mob.Pekka;

import java.util.Map;

/** 弱引用和对象身份共同保证换世界后复用实体编号不会串动画。 */
public final class HealthBarAnimation {
    private static final Map<LivingEntity, BarMotion> STATES =
            new MapMaker().weakKeys().makeMap();

    private HealthBarAnimation() {}

    static BarMotion.Frame sample(LivingEntity entity, float hp, float shield, float partialTick) {
        BarMotion state = STATES.computeIfAbsent(entity, ignored -> new BarMotion());
        return state.advance((double) entity.tickCount + partialTick, hp, shield, entity.getHealth(),
                entity instanceof Pekka pekka && pekka.evolved());
    }

    /** 为调用原有接口的附属保留快照格式。 */
    public static Snapshot update(LivingEntity entity, float hp, float shield, boolean hasShield) {
        var frame = sample(entity, hp, hasShield ? shield : 0, 0);
        return new Snapshot(frame.health(), frame.trail(), frame.shield(), frame.shieldTrail(),
                frame.shieldVisible(), Math.max(frame.hit(), frame.shieldHit()));
    }

    public record Snapshot(float healthRatio, float healthTrail, float shieldRatio,
                           float shieldTrail, boolean shieldVisible, float hitFlash) {}
}
