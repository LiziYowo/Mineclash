package org.liziyowo.mineclash;

import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.api.LevelScale;
import org.liziyowo.mineclash.client.healthbar.BarMotion;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerType;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;

import java.util.List;

/** 在项目根运行 ./gradlew check。失败时直接给出违反的规则。 */
public final class RegressionChecks {
    private static int checked;

    public static void main(String[] args) {
        levels();
        healing();
        damage();
        overflow();
        absorb();
        chainedHealing();
        visibility();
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

    private static List<BarMotion.Input> shield(float ratio) {
        return List.of(new BarMotion.Input(HealthLayerType.SHIELD, ratio, true));
    }

    private static List<BarMotion.Input> extra(float ratio) {
        return List.of(new BarMotion.Input(HealthLayerType.OVERFLOW, ratio, true));
    }

    private static void healing() {
        var hp = new BarMotion();
        check(hp.advance(0, .5f, extra(0), 50, true).pulse() == 0, "spawn");
        check(hp.advance(1, .6f, extra(0), 50, true).pulse() == 0, "ratio alone cannot heal");
        var healed = hp.advance(2, 1, extra(0), 100, true);
        check(healed.pulse() > 0, "HP increase");
        check(healed.equals(hp.advance(2, 1, extra(0), 100, true)), "paused frame");
        check(hp.advance(3, 1, extra(0), 100, true).pulse() > healed.pulse(), "attack phase");
        check(hp.advance(14, 1, extra(0), 100, true).pulse() == 0, "decay");
        check(hp.advance(15, 1, extra(.2f), 110, true).pulse() > 0, "overheal");
        check(hp.advance(16, 1, extra(.4f), 120, true).progress() == 0, "new pulse");
        check(hp.advance(17, 1, extra(.2f), 110, true).pulse() == 0, "hit during pulse");
        check(hp.advance(18, 1, extra(.4f), 120, false).pulse() == 0, "ordinary unit");
        check(hp.advance(45, 1, extra(.5f), 125, true).pulse() == 0, "return to view");
        check(hp.advance(0, .7f, extra(0), 70, true).hit() == 0, "clock reset");
    }

    private static void damage() {
        var hp = new BarMotion();
        hp.advance(0, 1, shield(1), 100, false);
        var broken = hp.advance(1, 1, shield(0), 100, false);
        check(broken.layers().getFirst().hit() == 1 && broken.hit() == 0, "separate hit timers");
        check(broken.layers().getFirst().trail() > broken.layers().getFirst().ratio(), "shield chip");
        var hit = hp.advance(2, .1f, shield(0), 10, false);
        check(hit.trail() > hit.health() && hit.hit() == 1, "health chip");
        for (int t=3;t<=50;t++) hit = hp.advance(t, .1f, shield(0), 10, false);
        check(!hit.layers().getFirst().visible(), "shield trail eventually vanishes");
        var clamp = hp.advance(100, 10, shield(-1), 1, false);
        check(clamp.health() == 1 && clamp.layers().getFirst().ratio() == 0, "saturating input");
    }

    private static void overflow() {
        var hp = new BarMotion();
        hp.advance(0, 1, extra(.4f), 140, true);
        var impact = hp.advance(1, .65f, extra(0), 65, true);
        check(impact.hit() == 1 && impact.pulse() == 0, "overflow impact flashes immediately");
        check(impact.health() == 1 && impact.layers().getFirst().visible(), "drain overflow first");
        for (int tick = 2; tick < 30; tick++) {
            var frame = hp.advance(tick, .65f, extra(0), 65, true);
            if (frame.layers().getFirst().visible()) check(frame.health() == 1, "hold during overflow trail");
        }
        var end = hp.advance(30, .65f, extra(0), 65, true);
        check(!end.layers().getFirst().visible() && end.health() == .65f, "base bar catches up");
        var two = List.of(new BarMotion.Input(HealthLayerType.SHIELD, .8f, true),
                new BarMotion.Input(HealthLayerType.SHIELD, .2f, true));
        var pair = hp.advance(31, .65f, two, 65, false).layers();
        check(pair.size() == 2 && pair.get(0).ratio() == .8f && pair.get(1).ratio() == .2f,
                "independent same-type layers");
        check(hp.advance(32, .65f, List.of(), 65, false).layers().isEmpty(), "removed layers");
    }

    /** 实际调用服务端结算函数。测试层只读计数器，无需世界、注册表或伤害来源。 */
    private static void absorb() {
        class Pools {
            float extra = 10, armor = 5;
            int blocks, breaks;
            boolean canBlock = true;
        }
        Pools pools = new Pools();
        var overflow = SimpleHealthLayer.overflow(() -> pools.extra, () -> 10, value -> pools.extra = value);
        var shield = SimpleHealthLayer.shield(() -> pools.armor, () -> 5, value -> pools.armor = value,
                () -> pools.armor > 0, () -> true, source -> pools.canBlock,
                source -> pools.blocks++, source -> pools.breaks++);
        List<HealthLayer> stack = List.of(overflow, shield);
        close(overflow.amount() / overflow.maxAmount(), 1, "full extra");
        close(shield.amount() / shield.maxAmount(), 1, "full shield");
        close(HealthLayers.absorb(stack, null, 7, 1), 0, "extra first");
        check(pools.extra == 3 && pools.armor == 5 && pools.blocks == 0, "only extra changed");
        close(HealthLayers.absorb(stack, null, 4, 1), 0, "one hit crosses layers");
        check(pools.extra == 0 && pools.armor == 4 && pools.blocks == 1, "one block event");
        close(HealthLayers.absorb(stack, null, 20, 1), 0, "real shield stops the breaking hit");
        check(pools.armor == 0 && pools.breaks == 1, "one break event");
        close(HealthLayers.absorb(stack, null, 20, 1), 20, "broken shield");
        pools.extra = 3;
        pools.armor = 5;
        pools.canBlock = false;
        close(HealthLayers.absorb(stack, null, 8, 1), 5, "bypass shield after extra");
        check(pools.armor == 5 && pools.breaks == 1, "bypass has no break callback");
        // 同一击在 2 级原生/卡牌单位上应扣 10 点，外部已缩放单位仍扣 11 点。
        for (LevelMode mode : LevelMode.values()) {
            double multiplier = mode.multiplier(2);
            int expected = mode == LevelMode.NATIVE || mode == LevelMode.CARD ? 10 : 11;
            close(HealthLayers.absorb(List.of(), null, 11, multiplier), expected, "no layers " + mode);
            pools.extra = 3;
            close(HealthLayers.absorb(List.of(overflow), null, 11, multiplier), expected - 3, "overflow to HP " + mode);
            pools.extra = 8;
            pools.armor = 5;
            pools.canBlock = true;
            close(HealthLayers.absorb(stack, null, 11, multiplier), 0, "shield stops damage " + mode);
            close(pools.armor, 13 - expected, "same mitigation before both layers " + mode);
        }
    }

    /** 以觉醒皮卡 156 点生命、最多 78 点溢出生命的顺序重放。 */
    private static void chainedHealing() {
        var hp = new BarMotion();
        hp.advance(0, 1, extra(0), 156, true);
        var full = hp.advance(1, 1, extra(1), 234, true);
        check(full.pulse() > 0, "full health can still gain overflow");
        var capped = hp.advance(2, 1, extra(1), 234, true);
        check(capped.progress() > 0, "heal at cap does not restart pulse");
        var partial = hp.advance(3, 1, extra(.5f), 195, true);
        check(partial.pulse() == 0 && partial.hit() == 1 && partial.health() == 1,
                "damage to overflow cancels pulse and flashes without changing base");
        var held = hp.advance(4, .5f, extra(0), 78, true);
        check(held.health() == 1 && held.layers().getFirst().visible(), "hold after crossing zero");
        var healed = hp.advance(5, 1, extra(.1f), 163.8f, true);
        check(healed.health() == 1 && healed.pulse() > 0, "another heal during drain");
        check(healed.equals(hp.advance(5, 1, extra(.1f), 163.8f, true)), "paused during drain");
        var late = hp.advance(19, 1, extra(.1f), 163.8f, true);
        check(late.health() == 1 && late.pulse() == 0, "no stale damage or late flash");
    }

    private static void visibility() {
        check(!new BarMotion().advance(0, 1, shield(1), 100, false).incomplete(), "full shield folds away");
        check(!new BarMotion().advance(0, 1, extra(1), 234, true).incomplete(), "full overflow folds away");
        check(!new BarMotion().advance(0, 1, extra(0), 156, true).incomplete(), "empty extra is inactive");
        check(new BarMotion().advance(0, 1, shield(.5f), 100, false).incomplete(), "damaged shield shows");
        check(new BarMotion().advance(0, 1, extra(.5f), 195, true).incomplete(), "incomplete overflow shows");
        check(new BarMotion().advance(0, .6f, shield(1), 60, false).incomplete(), "damaged main shows");
        var hidden = List.of(new BarMotion.Input(HealthLayerType.SHIELD, .2f, false));
        check(!new BarMotion().advance(0, 1, hidden, 100, false).incomplete(), "hidden shield ignored");
    }

    private static void frameRates() {
        // 同一伤害事件在第 1 刻到达。第 6 刻读数应与渲染帧率无关。
        var low = simulate(1);
        var high = simulate(12);
        close(low.health(), high.health(), "health time base");
        close(low.trail(), high.trail(), "health trail time base");
        close(low.layers().getFirst().ratio(), high.layers().getFirst().ratio(), "shield time base");
        close(low.layers().getFirst().trail(), high.layers().getFirst().trail(), "shield trail time base");
    }

    private static BarMotion.Frame simulate(int steps) {
        var hp = new BarMotion();
        hp.advance(0, 1, shield(1),100,false);
        var frame = hp.advance(1, .25f, shield(.5f),25,false);
        for (int i=1;i<=5*steps;i++) frame=hp.advance(1+(double)i/steps, .25f, shield(.5f),25,false);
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
