package org.liziyowo.mineclash;

import net.minecraft.world.damagesource.DamageSource;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.api.LevelScale;
import org.liziyowo.mineclash.entity.health.HealthLayer;
import org.liziyowo.mineclash.entity.health.HealthLayerDefinition;
import org.liziyowo.mineclash.entity.health.HealthLayers;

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
                close(mode.multiplier(n), scale ? Math.pow(1.1, n - 1) : 1, "exactly one multiplier");
            }
        }
    }

    /** 实际调用服务端结算函数。测试层只读计数器，无需世界或注册表。 */
    private static void absorb() {
        Pools pools = new Pools();
        var overflow = new TestLayer(pools, false);
        var shield = new TestLayer(pools, true);
        List<HealthLayer> stack = List.of(overflow, shield);
        close(overflow.amount() / overflow.capacity(), 1, "full extra");
        close(shield.amount() / shield.capacity(), 1, "full shield");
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
        check(Math.abs(a - b) < .00001, rule);
    }

    private static void check(boolean valid, String rule) {
        if (!valid) throw new AssertionError(rule);
        checked++;
    }

    private static final class Pools {
        float extra = 10, armor = 5;
        int blocks, breaks;
        boolean canBlock = true;
    }

    /** 只实现结算需要的生命层行为，避免依赖数据包或实体注册表。 */
    private static final class TestLayer implements HealthLayer {
        private final Pools pools;
        private final boolean shield;

        private TestLayer(Pools pools, boolean shield) {
            this.pools = pools;
            this.shield = shield;
        }

        @Override
        public HealthLayerDefinition definition() {
            return null;
        }

        @Override
        public float amount() {
            return shield ? pools.armor : pools.extra;
        }

        @Override
        public float capacity() {
            return shield ? 5.0F : 10.0F;
        }

        @Override
        public void setAmount(float amount) {
            if (shield) pools.armor = amount;
            else pools.extra = amount;
        }

        @Override
        public boolean canBlock(DamageSource source) {
            return !shield || pools.canBlock;
        }

        @Override
        public boolean passesExcess() {
            return !shield;
        }

        @Override
        public void onBlocked(DamageSource source) {
            if (shield) pools.blocks++;
        }

        @Override
        public void onBroken(DamageSource source) {
            if (shield) pools.breaks++;
        }
    }
}
