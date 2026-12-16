package org.liziyowo.mineclash.combat;

/**
 * 远程攻击的弹道模式。
 */
public enum TrajectoryMode {
    /** 沿瞄准方向以固定或随机初速发射，后续飞行由弹体自身物理决定。 */
    STRAIGHT,
    /** 抛物线弹道：根据 {@link BallisticConstraint} 反解初速度或发射俯仰角。 */
    BALLISTIC
}
