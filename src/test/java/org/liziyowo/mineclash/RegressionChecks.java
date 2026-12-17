package org.liziyowo.mineclash;

import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.api.LevelScale;
import org.liziyowo.mineclash.client.healthbar.BarMotion;

/** 在项目根运行 ./gradlew check。失败时直接给出违反的规则。 */
public final class RegressionChecks {
    private static int checked;

    public static void main(String[] args) {
        levels();
        healing();
        damage();
        frameRates();
        System.out.println("MineClash regression checks passed: " + checked);
    }

    private static void levels() {
        check(LevelScale.factor(1) == 1, "level 1 base");
        check(LevelScale.clamp(Integer.MIN_VALUE) == 1, "minimum");
        check(LevelScale.clamp(Integer.MAX_VALUE) == 99, "maximum");
        check(LevelMode.modeOf(-1) == LevelMode.NATIVE, "unknown modes return native");
        for (LevelMode mode : LevelMode.values()) {
            for (int n = 1; n <= LevelScale.MAX; n++) {
                int packed = mode.pack(n);
                check(LevelMode.levelOf(packed) == n, "level round trip");
                check(LevelMode.modeOf(packed) == mode, "mode round trip");
                if (mode == LevelMode.NATIVE) check(packed == n, "legacy data");
                boolean scale = mode == LevelMode.NATIVE || mode == LevelMode.CARD;
                close(mode.multiplier(n), scale ? Math.pow(1.1, n-1) : 1, "exactly one multiplier");
            }
        }
    }

    private static void healing() {
        var hp = new BarMotion();
        check(hp.advance(0, .5f, 0, 50, true).pulse() == 0, "spawn");
        check(hp.advance(1, .6f, 0, 50, true).pulse() == 0, "ratio alone cannot heal");
        var healed = hp.advance(2, 1, 0, 100, true);
        check(healed.pulse() > 0, "HP increase");
        check(healed.equals(hp.advance(2, 1, 0, 100, true)), "paused frame");
        check(hp.advance(3, 1, 0, 100, true).pulse() > healed.pulse(), "attack phase");
        check(hp.advance(14, 1, 0, 100, true).pulse() == 0, "decay");
        check(hp.advance(15, 1, .2f, 110, true).pulse() > 0, "overheal");
        check(hp.advance(16, 1, .4f, 120, true).progress() == 0, "new pulse");
        check(hp.advance(17, 1, .2f, 110, true).pulse() == 0, "hit during pulse");
        check(hp.advance(18, 1, .4f, 120, false).pulse() == 0, "ordinary unit");
        check(hp.advance(45, 1, .5f, 125, true).pulse() == 0, "return to view");
        check(hp.advance(0, .7f, 0, 70, true).hit() == 0, "clock reset");
    }

    private static void damage() {
        var hp = new BarMotion();
        hp.advance(0, 1, 1, 100, false);
        var broken = hp.advance(1, 1, 0, 100, false);
        check(broken.shieldHit() == 1 && broken.hit() == 0, "separate hit timers");
        check(broken.shieldTrail() > broken.shield(), "shield chip");
        var hit = hp.advance(2, .1f, 0, 10, false);
        check(hit.trail() > hit.health() && hit.hit() == 1, "health chip");
        for (int t=3;t<=50;t++) hit = hp.advance(t, .1f, 0, 10, false);
        check(!hit.shieldVisible(), "shield trail eventually vanishes");
        var clamp = hp.advance(100, 10, -1, 1, false);
        check(clamp.health() == 1 && clamp.shield() == 0, "saturating input");
    }

    private static void frameRates() {
        // 同一伤害事件在第 1 刻到达。第 6 刻读数应与渲染帧率无关。
        var low = simulate(1);
        var high = simulate(12);
        close(low.health(), high.health(), "health time base");
        close(low.trail(), high.trail(), "health trail time base");
        close(low.shield(), high.shield(), "shield time base");
        close(low.shieldTrail(), high.shieldTrail(), "shield trail time base");
    }

    private static BarMotion.Frame simulate(int steps) {
        var hp = new BarMotion();
        hp.advance(0,1,1,100,false);
        var frame = hp.advance(1,.25f,.5f,25,false);
        for (int i=1;i<=5*steps;i++) frame=hp.advance(1+(double)i/steps,.25f,.5f,25,false);
        return frame;
    }

    private static void close(double a, double b, String rule) {
        check(Math.abs(a-b)<.00001, rule);
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
        checked++;
    }
}
