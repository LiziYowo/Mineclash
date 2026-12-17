package org.liziyowo.mineclash.api;

/**
 * 等级只有一个起点。1 级用原值，每升一级乘 1.1。
 * 预先算完 99 个倍率，战斗中直接查表。此类不引用 Minecraft，可单独测试。
 */
public final class LevelScale {
    public static final int MIN = 1;
    public static final int MAX = 99;

    private static final double[] FACTORS = new double[MAX + 1];

    static {
        for (int i = MIN; i <= MAX; i++) FACTORS[i] = Math.pow(1.1, i - MIN);
    }

    private LevelScale() {}

    public static int clamp(int level) {
        return Math.clamp(level, MIN, MAX);
    }

    public static double factor(int level) {
        return FACTORS[clamp(level)];
    }
}
