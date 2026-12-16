package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 客户端血条动画状态：平滑血量、掉血拖尾、受击闪烁与护盾破裂。
 *
 * <p>状态按实体弱引用缓存，基于真实时间推进；血条几何与等级牌两阶段在同一帧内
 * 各调用一次，因此使用时间差推进，第二次调用的 dt 接近 0。</p>
 */
public final class HealthBarAnimation {
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private static final float HEALTH_DAMAGE_RATE = 16.0F;
    private static final float HEALTH_HEAL_RATE = 10.0F;
    private static final float HEALTH_TRAIL_RATE = 2.5F;
    private static final float SHIELD_DAMAGE_RATE = 20.0F;
    private static final float SHIELD_HEAL_RATE = 12.0F;
    private static final float SHIELD_TRAIL_RATE = 4.0F;
    private static final float HIT_FLASH_DECAY = 5.0F;
    private static final float SHIELD_BREAK_DECAY = 2.5F;
    private static final float EPSILON = 1.0E-4F;

    private HealthBarAnimation() {
    }

    public static Snapshot update(LivingEntity entity, float healthRatio, float shieldRatio,
                                  boolean actualHasShield) {
        float health = clamp01(healthRatio);
        float shield = clamp01(shieldRatio);
        long now = System.nanoTime();

        State state = STATES.get(entity);
        if (state == null) {
            state = new State(health, shield, now);
            STATES.put(entity, state);
        }

        float dt = (now - state.lastUpdateNanos) / 1_000_000_000.0F;
        state.lastUpdateNanos = now;
        if (dt < 0.0F) {
            dt = 0.0F;
        } else if (dt > 0.1F) {
            dt = 0.1F;
        }

        if (health < state.lastHealthInput - EPSILON || shield < state.lastShieldInput - EPSILON) {
            state.hitFlash = 1.0F;
        }
        if (state.lastShieldInput > EPSILON && shield <= EPSILON) {
            state.shieldBreak = 1.0F;
        }
        state.lastHealthInput = health;
        state.lastShieldInput = shield;

        boolean healingHealth = health > state.displayHealth + EPSILON;
        if (healingHealth) {
            state.healthTrail = state.displayHealth;
        }
        state.displayHealth = approach(state.displayHealth, health, dt,
                health < state.displayHealth ? HEALTH_DAMAGE_RATE : HEALTH_HEAL_RATE);
        if (healingHealth) {
            state.healthTrail = state.displayHealth;
        } else {
            state.healthTrail = Math.max(state.healthTrail, state.displayHealth);
            state.healthTrail = approach(state.healthTrail, state.displayHealth, dt, HEALTH_TRAIL_RATE);
        }

        boolean healingShield = shield > state.displayShield + EPSILON;
        if (healingShield) {
            state.shieldTrail = state.displayShield;
        }
        state.displayShield = approach(state.displayShield, shield, dt,
                shield < state.displayShield ? SHIELD_DAMAGE_RATE : SHIELD_HEAL_RATE);
        if (healingShield) {
            state.shieldTrail = state.displayShield;
        } else {
            state.shieldTrail = Math.max(state.shieldTrail, state.displayShield);
            state.shieldTrail = approach(state.shieldTrail, state.displayShield, dt, SHIELD_TRAIL_RATE);
        }

        state.hitFlash = Math.max(0.0F, state.hitFlash - dt * HIT_FLASH_DECAY);
        state.shieldBreak = Math.max(0.0F, state.shieldBreak - dt * SHIELD_BREAK_DECAY);

        boolean shieldVisible = actualHasShield
                || shield > EPSILON
                || state.displayShield > EPSILON
                || state.shieldBreak > EPSILON;

        return new Snapshot(
                clamp01(state.displayHealth),
                clamp01(state.healthTrail),
                clamp01(state.displayShield),
                clamp01(state.shieldTrail),
                shieldVisible,
                state.hitFlash,
                state.shieldBreak
        );
    }

    private static float approach(float current, float target, float dt, float rate) {
        if (dt <= 0.0F) {
            return current;
        }
        float factor = 1.0F - (float) Math.exp(-rate * dt);
        float next = current + (target - current) * factor;
        return Math.abs(next - target) < EPSILON ? target : next;
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /**
     * 当前帧用于渲染的快照。healthRatio/shieldRatio 为平滑后的显示比例，
     * *Trail 为拖尾层的目标比例，shieldVisible 会在护盾破裂动画期间继续为 true。
     */
    public record Snapshot(
            float healthRatio,
            float healthTrail,
            float shieldRatio,
            float shieldTrail,
            boolean shieldVisible,
            float hitFlash,
            float shieldBreak
    ) {
    }

    private static final class State {
        float displayHealth;
        float healthTrail;
        float displayShield;
        float shieldTrail;
        float lastHealthInput;
        float lastShieldInput;
        float hitFlash;
        float shieldBreak;
        long lastUpdateNanos;

        State(float health, float shield, long now) {
            this.displayHealth = health;
            this.healthTrail = health;
            this.displayShield = shield;
            this.shieldTrail = shield;
            this.lastHealthInput = health;
            this.lastShieldInput = shield;
            this.lastUpdateNanos = now;
        }
    }
}
