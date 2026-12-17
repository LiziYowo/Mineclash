package org.liziyowo.mineclash.entity.health;

/**
 * 可吸收伤害的生命层类型。
 */
public enum HealthLayerType {
    /** 真护盾：独立于本体生命，可以破盾并参与护盾相关表现。 */
    SHIELD,
    /** 溢出生命：叠在最大生命值之上的额外生命，溢出伤害会继续传给下层。 */
    OVERFLOW
}
