package org.liziyowo.mineclash.combat;

/**
 * 远程攻击的弹道模式。
 */
public enum TrajectoryMode {
    /** 沿瞄准方向以固定或随机初速发射，后续飞行由弹体自身物理决定。 */
    STRAIGHT,
    /** 按重力与空气阻力反解初速度，使弹体在指定飞行时间后到达瞄准点。 */
    BALLISTIC,
    /** 追踪发射（如冰雪精灵）：只计算初始冲量，飞行中的追踪由单位自己处理。 */
    HOMING,
    /** 即时命中，没有飞行弹体。 */
    HITSCAN
}
