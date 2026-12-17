package org.liziyowo.mineclash.api;

/**
 * 谁负责计算伤害和血量？每个生物只选一种。
 * NATIVE 保留原生刷怪蛋与旧存档的计算顺序。CARD 让护盾也参与等级换算。
 * EXTERNAL 表示联动方已经写好了实际属性，本模组只显示等级与外观。
 */
public enum LevelMode {
    NATIVE(0), CARD(1), EXTERNAL(2), EVOLVED(3), HERO(4);

    private final int id;

    LevelMode(int id) { this.id = id; }

    public int id() { return id; }

    public static LevelMode fromId(int id) {
        return switch (id) {
            case 1 -> CARD;
            case 2 -> EXTERNAL;
            case 3 -> EVOLVED;
            case 4 -> HERO;
            default -> NATIVE;
        };
    }

    public double multiplier(int level) {
        return this == CARD || this == NATIVE ? LevelScale.factor(level) : 1;
    }

    // 复用已有的一个同步整数。低 8 位是等级，普通实体的网络值保持不变。
    // 存档始终写两个可读字段，避免将网络编码带入旧世界。
    public int pack(int level) { return id << 8 | LevelScale.clamp(level); }

    public static int levelOf(int packed) { return LevelScale.clamp(packed & 0xff); }

    public static LevelMode modeOf(int packed) { return fromId(packed >>> 8); }
}
