package org.liziyowo.mineclash.client.renderer;

import com.google.common.collect.MapMaker;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.liziyowo.mineclash.CRVisualState;

import java.util.Map;

/** 模型和血条共用实体的游戏时钟。暂停时不推进，同一帧查询多次也只推进一次。 */
@OnlyIn(Dist.CLIENT)
public final class RageScale {
    public static final float BASE = 1;
    public static final float RAGE = 1.1f;
    public static final float SPEED = 6;

    private static final Map<LivingEntity, Holder> STATE = new MapMaker().weakKeys().makeMap();

    private RageScale() {}

    public static float forEntity(LivingEntity entity) { return forEntity(entity, 0); }

    public static float forEntity(LivingEntity entity, float partial) {
        boolean raging = CRVisualState.isRaged(entity);
        Holder state = STATE.get(entity);
        double now = (double) entity.tickCount + partial;
        if (state == null) {
            if (!raging) return BASE;
            STATE.put(entity, new Holder(now));
            return BASE;
        }
        double elapsed = Math.clamp(now - state.time, 0, 5);
        if (elapsed == 0) return state.value;
        state.time = now;
        float target = raging ? RAGE : BASE;
        if (state.value != target) {
            state.value += (target - state.value) * (float) -Math.expm1(-SPEED * elapsed / 20);
            if (Math.abs(target - state.value) < .0001f) state.value = target;
        }
        if (state.value == BASE && !raging) STATE.remove(entity);
        return state.value;
    }

    private static final class Holder {
        float value = BASE;
        double time;
        Holder(double time) { this.time = time; }
    }
}
