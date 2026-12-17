package org.liziyowo.mineclash.client.healthbar;

import org.liziyowo.mineclash.entity.health.HealthLayerType;

import java.util.ArrayList;
import java.util.List;

/**
 * 每个单位各持有一份动画状态。输入是游戏刻和生命值，状态中不存实体、渲染器或生命层对象。
 * 在普通 JVM 上就可以重放受伤、治疗、暂停和同一击贯穿多层的过程。
 */
public final class BarMotion {
    public record Input(HealthLayerType type, float ratio, boolean hudVisible) {}
    public record Layer(HealthLayerType type, float ratio, float trail, boolean hudVisible, float hit) {
        public boolean visible() { return hudVisible && (ratio > EPS || trail > EPS); }
    }
    public record Frame(float health, float trail, float hit, float pulse, float progress, List<Layer> layers) {
        /** 只统计参与显示的层。全满后折回等级牌，零值且无拖尾的层不算残缺。 */
        public boolean incomplete() {
            if (health < FULL || trail < FULL) return true;
            for (Layer layer : layers) {
                if (layer.visible() && (layer.ratio() < FULL || layer.trail() < FULL)) return true;
            }
            return false;
        }
    }

    private static final float FULL = 1 - .001f;

    private static final float EPS = .0001f;
    private static final double HEAL_TICKS = 12;
    private double time = Double.NaN;
    private double healedAt = Double.NEGATIVE_INFINITY;
    private float previousTotal;
    private final Track main = new Track(null);
    private final List<Track> tracks = new ArrayList<>();

    public Frame advance(double now, float hpRatio, List<Input> layers, float total, boolean canFlash) {
        // 重新进入视野或时间回退时直接复位，避免把离场期间的变动当成一次治疗或伤害。
        boolean reset = Double.isNaN(time) || now < time || now - time > 20;
        double dt = reset ? 0 : now - time;
        time = now;
        if (reset || !canFlash || total < previousTotal - EPS) healedAt = Double.NEGATIVE_INFINITY;
        else if (total > previousTotal + EPS) healedAt = now;
        previousTotal = total;

        List<Layer> result = layers.isEmpty() ? List.of() : new ArrayList<>(layers.size());
        while (tracks.size() > layers.size()) tracks.removeLast();
        boolean draining = false;
        for (int i = 0; i < layers.size(); i++) {
            Input input = layers.get(i);
            // 同类多层按伤害吸收顺序区分。换层时不接续前一个护盾的动画。
            if (i == tracks.size()) tracks.add(new Track(input.type()));
            if (tracks.get(i).type != input.type()) tracks.set(i, new Track(input.type()));
            Track track = tracks.get(i);
            track.step(now, dt, input.ratio(), reset, false);
            Layer snapshot = new Layer(input.type(), track.shown, track.trail, input.hudVisible(), track.flash(now));
            result.add(snapshot);
            if (input.type() == HealthLayerType.OVERFLOW && snapshot.hudVisible()) {
                main.hitAt = Math.max(main.hitAt, track.hitAt);
                // 同一击贯穿溢出生命和主血条时，先播完右侧区段，受击闪光则立即出现。
                draining |= input.ratio() <= EPS && snapshot.visible();
            }
        }
        main.step(now, dt, hpRatio, reset, draining);
        float progress = unit((float) ((now - healedAt) / HEAL_TICKS));
        float pulse = Math.min(1, .34f + progress * 8) * (1 - progress) * (1 - progress);
        return new Frame(main.shown, main.trail, main.flash(now), pulse, progress, List.copyOf(result));
    }

    /** 主生命、护盾与溢出生命共用插值，只有时间常量和受击计时相互独立。 */
    private static final class Track {
        private final HealthLayerType type;
        private double hitAt = Double.NEGATIVE_INFINITY;
        private float previous = Float.NaN;
        private float shown, trail, target;

        Track(HealthLayerType type) { this.type = type; }

        void step(double now, double dt, float ratio, boolean reset, boolean hold) {
            float value = unit(ratio);
            if (reset || Float.isNaN(previous)) {
                shown = trail = target = previous = value;
                hitAt = Double.NEGATIVE_INFINITY;
                return;
            }
            if (value < previous - EPS) hitAt = now;
            previous = value;
            if (!hold || value > target) target = value;
            // 同一时刻重复采样必须逐位相同，不能在零步长时反复舍入。
            if (dt == 0) return;
            double speed = type == null ? (target < shown ? .90 : .53) : .77;
            shown = toward(shown, target, dt, speed);
            double trailSpeed = type == HealthLayerType.OVERFLOW ? .60 : type == null ? .153 : .23;
            trail = target >= shown ? shown : Math.max(shown, toward(trail, target, dt, trailSpeed));
        }

        float flash(double now) { return unit(1 - (float) (now - hitAt) / 4); }
    }

    private static float toward(float current, float target, double dt, double rate) {
        float next = (float) (target + (current - target) * Math.exp(-rate * dt));
        return Math.abs(next - target) <= EPS ? target : next;
    }

    private static float unit(float value) {
        return Math.clamp(value, 0f, 1f);
    }
}
