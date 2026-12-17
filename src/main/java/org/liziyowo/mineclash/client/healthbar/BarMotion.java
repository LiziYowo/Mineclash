package org.liziyowo.mineclash.client.healthbar;

/**
 * 单个单位的血条动画。时间单位是游戏刻，输入可以包含小数。
 * 只保存数值，既不持有实体，也不依赖渲染器，便于在普通 JVM 里验证时序。
 */
public final class BarMotion {
    public record Frame(float health, float trail, float shield, float shieldTrail,
                        float hit, float shieldHit, float pulse, float progress) {
        public boolean shieldVisible() { return shield > EPS || shieldTrail > EPS; }
    }

    private static final float EPS = .0001f;
    private static final double HEAL_TICKS = 12;
    private double time = Double.NaN;
    private double healedAt = Double.NEGATIVE_INFINITY;
    private double hitAt = Double.NEGATIVE_INFINITY;
    private double shieldHitAt = Double.NEGATIVE_INFINITY;
    private float previousHealth, previousShield, previousTotal;
    private float shown, trail, armor, armorTrail;

    public Frame advance(double now, float hpRatio, float shieldRatio, float total, boolean canFlash) {
        float hp = unit(hpRatio);
        float shield = unit(shieldRatio);
        // 第一次看到、切换维度或长时间离开画面时，直接对齐当前值，不补播旧伤害。
        if (Double.isNaN(time) || now < time || now - time > 20) {
            shown = trail = previousHealth = hp;
            armor = armorTrail = previousShield = shield;
            previousTotal = total;
            healedAt = hitAt = shieldHitAt = Double.NEGATIVE_INFINITY;
            time = now;
        }
        double dt = now - time;
        time = now;
        if (hp < previousHealth - EPS) hitAt = now;
        if (shield < previousShield - EPS) shieldHitAt = now;
        // 蝴蝶到达时生命或溢出生命才会上升。击杀、刷出、调整显示比例都不会提前闪烁。
        if (!canFlash || total < previousTotal - EPS) healedAt = Double.NEGATIVE_INFINITY;
        else if (total > previousTotal + EPS) healedAt = now;
        previousHealth = hp;
        previousShield = shield;
        previousTotal = total;

        shown = toward(shown, hp, dt, hp < shown ? .90 : .53);
        armor = toward(armor, shield, dt, .77);
        trail = hp >= shown ? shown : Math.max(shown, toward(trail, hp, dt, .153));
        armorTrail = shield >= armor ? armor : Math.max(armor, toward(armorTrail, shield, dt, .23));

        float progress = unit((float) ((now - healedAt) / HEAL_TICKS));
        // 一刻快速起亮，随后收窄并衰减。尾段留给沿着血条滑行的高光。
        float pulse = Math.min(1, .34f + progress * 8) * (1 - progress) * (1 - progress);
        return new Frame(shown, trail, armor, armorTrail,
                unit(1 - (float)(now - hitAt) / 4), unit(1 - (float)(now - shieldHitAt) / 4), pulse, progress);
    }

    private static float toward(float current, float target, double dt, double rate) {
        if (Math.abs(target - current) <= EPS) return target;
        return (float) (target + (current - target) * Math.exp(-rate * dt));
    }

    private static float unit(float value) {
        return Math.clamp(value, 0f, 1f);
    }
}
