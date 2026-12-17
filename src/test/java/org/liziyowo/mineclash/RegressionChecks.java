package org.liziyowo.mineclash;

import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.api.LevelScale;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.health.SimpleHealthLayer;

import java.util.List;

/** 在项目根运行 ./gradlew check。失败时直接给出违反的规则。 */
public final class RegressionChecks {
    private static int checked;

    public static void main(String[] args) {
        levels();
        absorb();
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

    private static void close(double a, double b, String rule) {
        check(Math.abs(a-b)<.00001, rule);
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
        checked++;
    }
}
