package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 客户端血条动画状态：平滑血量、掉血拖尾、受击/回复闪烁与附加生命层。
 *
 * <p>主血条的 {@code healthRatio}/{@code healthTrail} 表示“本体 + 右侧额外生命”的总生命量，
 * 右侧额外层不再单独驱动自己的填充/拖尾动画。</p>
 */
public final class HealthBarAnimation {
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private static final float HEALTH_DAMAGE_RATE = 16.0F;
    private static final float HEALTH_HEAL_RATE = 10.0F;
    private static final float HEALTH_TRAIL_RATE = 2.5F;
    private static final float LAYER_DAMAGE_RATE = 20.0F;
    private static final float LAYER_HEAL_RATE = 12.0F;
    private static final float LAYER_TRAIL_RATE = 4.0F;
    private static final float HIT_FLASH_DECAY = 5.0F;
    private static final float EPSILON = 1.0E-4F;

    private HealthBarAnimation() {
    }

    public static Snapshot update(LivingEntity entity, float healthRatio, List<HealthLayer> layers) {
        float health = Math.max(0.0F, healthRatio);
        long now = System.nanoTime();

        State state = STATES.get(entity);
        if (state == null) {
            state = new State(health, now);
            STATES.put(entity, state);
        }

        float dt = (now - state.lastUpdateNanos) / 1_000_000_000.0F;
        state.lastUpdateNanos = now;
        if (dt < 0.0F) {
            dt = 0.0F;
        } else if (dt > 0.1F) {
            dt = 0.1F;
        }

        if (Math.abs(health - state.lastHealthInput) > EPSILON) {
            state.healthHitFlash = 1.0F;
        }
        state.lastHealthInput = health;

        List<LayerSnapshot> layerSnapshots = new ArrayList<>(layers.size());
        for (HealthLayer layer : layers) {
            float layerMax = Math.max(0.0F, layer.capacity());
            float ratio = layerMax > 0.0F ? clamp01(layer.amount() / layerMax) : 0.0F;
            // 层会按需创建/移除，用稳定类型作键，避免前面的层消失导致后续层动画状态错位。
            ResourceLocation key = layer.id();
            LayerState layerState = state.layerStates.computeIfAbsent(key, ignored -> new LayerState(ratio));
            if (layer.hud().sharesHealthFlash()) {
                // 计入本体生命的层与本体生命共用“血条受击/回复”闪烁。
                if (Math.abs(ratio - layerState.lastInput) > EPSILON) {
                    state.healthHitFlash = 1.0F;
                }
            } else if (ratio < layerState.lastInput - EPSILON) {
                // 护盾等其他附加层的闪烁独立，不会带动主血条。
                layerState.hitFlash = 1.0F;
            }
            layerState.lastInput = ratio;

            boolean healingLayer = ratio > layerState.display + EPSILON;
            if (healingLayer) {
                layerState.trail = layerState.display;
            }
            layerState.display = approach(layerState.display, ratio, dt,
                    ratio < layerState.display ? LAYER_DAMAGE_RATE : LAYER_HEAL_RATE);
            if (healingLayer) {
                layerState.trail = layerState.display;
            } else {
                layerState.trail = Math.max(layerState.trail, layerState.display);
                layerState.trail = approach(layerState.trail, layerState.display, dt, LAYER_TRAIL_RATE);
            }

            boolean hudVisible = layer.isHudVisible();
            boolean visible = hudVisible
                    && (ratio > EPSILON || layerState.display > EPSILON);
            layerState.hitFlash = Math.max(0.0F, layerState.hitFlash - dt * HIT_FLASH_DECAY);
            layerSnapshots.add(new LayerSnapshot(
                    layer.id(),
                    layer.hud(),
                    clamp01(layerState.display),
                    clamp01(layerState.trail),
                    hudVisible,
                    visible,
                    layerState.hitFlash,
                    layerMax
            ));
        }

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

        state.healthHitFlash = Math.max(0.0F, state.healthHitFlash - dt * HIT_FLASH_DECAY);

        return new Snapshot(
                Math.max(0.0F, state.displayHealth),
                Math.max(0.0F, state.healthTrail),
                List.copyOf(layerSnapshots),
                state.healthHitFlash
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
     * 当前帧用于渲染的快照。healthRatio 为平滑后的总生命比例，healthTrail 为总拖尾比例。
     */
    public record Snapshot(
            float healthRatio,
            float healthTrail,
            List<LayerSnapshot> layers,
            float healthHitFlash
    ) {
    }

    /**
     * 单个附加生命层的当前显示值。
     */
    public record LayerSnapshot(
            ResourceLocation id,
        HealthLayerDefinition.Hud hud,
            float ratio,
            float trail,
            boolean hudVisible,
            boolean visible,
            float hitFlash,
            float capacity
    ) {
    }

    private static final class LayerState {
        float display;
        float trail;
        float lastInput;
        float hitFlash;

        LayerState(float initial) {
            this.display = initial;
            this.trail = initial;
            this.lastInput = initial;
        }
    }

    private static final class State {
        float displayHealth;
        float healthTrail;
        float lastHealthInput;
        float healthHitFlash;
        long lastUpdateNanos;
        final Map<ResourceLocation, LayerState> layerStates = new HashMap<>();

        State(float health, long now) {
            this.displayHealth = health;
            this.healthTrail = health;
            this.lastHealthInput = health;
            this.lastUpdateNanos = now;
        }
    }
}
