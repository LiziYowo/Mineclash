package org.liziyowo.mineclash.api;

import java.util.Map;

/** 两个模组都有的兵种用同一份 1 级资料。距离单位为方块，生命单位为半颗心。 */
public record TroopStats(double health, double damage, double shield, double range) {
    public static final TroopStats SKELETON = new TroopStats(3, 3, 0, 0);
    public static final TroopStats BARBARIAN = new TroopStats(29, 7.5, 0, 0);
    public static final TroopStats RECRUIT = new TroopStats(22, 5.5, 10, 0);
    public static final TroopStats WITCH = new TroopStats(32, 5.5, 0, 11);

    // IMC 边界只传通用 Java 类型，接收方无需导入这个 record。
    private Map<String, Double> fields() {
        return Map.of("health", health, "damage", damage, "shield", shield, "range", range);
    }

    static Map<String, Map<String, Double>> export() {
        return Map.of("skeleton", SKELETON.fields(), "barbarian", BARBARIAN.fields(),
                "recruit", RECRUIT.fields(), "witch", WITCH.fields());
    }
}
