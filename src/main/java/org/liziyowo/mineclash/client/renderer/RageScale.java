package org.liziyowo.mineclash.client.renderer;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.liziyowo.mineclash.CRVisualState;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 狂暴时实体「体积放大」的平滑缩放系数（仅客户端）。
 *
 * <p>系数在 {@code [1.0, 1.1]} 之间基于时间做指数缓动：进入狂暴时由 1.0 平滑涨到 1.1，
 * 退出后由 1.1 平滑回 1.0。模型（原版 / GeoLib）、等级铭牌、头顶血条都从这里取同一个系数，
 * 保证同一帧内数值一致、不会因各处推进时机不同而产生抖动。</p>
 *
 * <p>缓动用真实流逝时间推进（而非「每帧固定步长」），因此同一帧内被多处调用时，只有首次调用
 * 推进明显、其余几次因 {@code dt≈0} 几乎不前进，天然避免重复累加；卡顿后 {@code dt} 也会被钳制，
 * 不会瞬移。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class RageScale {

    /** 静息 / 非狂暴时的系数。 */
    public static final float BASE = 1.0F;
    /** 狂暴时的目标系数（体积放大到 1.1 倍）。 */
    public static final float RAGE = 1.1F;
    /** 缓动速率：越大过渡越快。约 1/SPEED 秒达 63%，2~3 倍时长基本到位。 */
    public static final float SPEED = 6.0F;

    private static final Map<LivingEntity, Holder> STATE = new WeakHashMap<>();

    private RageScale() {
    }

    /**
     * 取该实体当前帧的狂暴缩放系数，并顺势推进缓动。
     *
     * @param entity 任意活体实体（非 {@code LivingEntity} 调用方自行保证）
     * @return 当前缩放系数，范围约 {@code [1.0, 1.1]}；静息时精确为 1.0
     */
    public static float forEntity(LivingEntity entity) {
        long now = System.currentTimeMillis();
        Holder h = STATE.get(entity);
        if (h == null) {
            h = new Holder(BASE, now);
            STATE.put(entity, h);
        }
        float target = CRVisualState.isRaged(entity) ? RAGE : BASE;
        float dt = (now - h.last) / 1000.0F;
        h.last = now;
        if (dt < 0.0F) {
            dt = 0.0F;
        } else if (dt > 0.25F) {
            dt = 0.25F; // 钳制：标签页切回/卡顿后不瞬移
        }
        float k = 1.0F - (float) Math.exp(-SPEED * dt);
        h.value += (target - h.value) * k;
        if (Math.abs(h.value - target) < 1.0E-4F) {
            h.value = target; // 贴合后吸附，避免浮点残留
        }
        return h.value;
    }

    private static final class Holder {
        float value;
        long last;

        Holder(float value, long last) {
            this.value = value;
            this.last = last;
        }
    }
}
