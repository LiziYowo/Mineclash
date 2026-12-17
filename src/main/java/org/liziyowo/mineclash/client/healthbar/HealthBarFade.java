package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import com.google.common.collect.MapMaker;

/**
 * 血条与等级牌的淡入淡出状态。
 *
 * <p>presence 控制整个 HUD 随实体进入/离开视野时的淡入淡出；
 * bar 控制血条在“应显示/应隐藏”之间切换时的淡入淡出。
 * 通道分别计时，避免同一帧内多次读取导致其中一路不推进。</p>
 */
public final class HealthBarFade {
    private static final Map<LivingEntity, State> STATES = new MapMaker().weakKeys().makeMap();
    private static final float FADE_IN_RATE = 14.0F;
    private static final float FADE_OUT_RATE = 9.0F;
    private static final float MAX_DELTA_SECONDS = 0.1F;
    private static final float EPSILON = 0.002F;

    private HealthBarFade() {
    }

    public static float updateBar(LivingEntity entity, boolean visible) {
        return update(state(entity).bar, visible);
    }

    public static float updatePresence(LivingEntity entity, boolean visible) {
        return update(state(entity).presence, visible);
    }

    public static float barAlpha(LivingEntity entity) {
        State state = STATES.get(entity);
        return state != null ? state.bar.alpha : 0.0F;
    }

    public static float presenceAlpha(LivingEntity entity) {
        State state = STATES.get(entity);
        return state != null ? state.presence.alpha : 0.0F;
    }

    public static boolean isPresenceActive(LivingEntity entity) {
        return presenceAlpha(entity) > EPSILON;
    }

    private static State state(LivingEntity entity) {
        return STATES.computeIfAbsent(entity, ignored -> new State());
    }

    private static float update(Channel channel, boolean visible) {
        long now = System.nanoTime();
        if (channel.lastUpdateNanos == 0L) {
            channel.lastUpdateNanos = now;
            return channel.alpha;
        }
        float dt = (now - channel.lastUpdateNanos) / 1_000_000_000.0F;
        channel.lastUpdateNanos = now;
        if (dt < 0.0F) {
            dt = 0.0F;
        } else if (dt > MAX_DELTA_SECONDS) {
            dt = MAX_DELTA_SECONDS;
        }
        float target = visible ? 1.0F : 0.0F;
        float rate = target > channel.alpha ? FADE_IN_RATE : FADE_OUT_RATE;
        float factor = 1.0F - (float) Math.exp(-rate * dt);
        channel.alpha += (target - channel.alpha) * factor;
        if (Math.abs(target - channel.alpha) < EPSILON) {
            channel.alpha = target;
        }
        return channel.alpha;
    }

    private static final class State {
        final Channel bar = new Channel();
        final Channel presence = new Channel();
    }

    private static final class Channel {
        float alpha;
        long lastUpdateNanos;
    }
}
