package org.liziyowo.mineclash.combat;

/**
 * 瞄准点的目标移动预判方式。
 */
public enum AimMode {
    /** 瞄准目标当前位置。 */
    CURRENT,
    /** 在目标当前位置上叠加目标当前每 tick 位移（按 1 tick 预判）。 */
    LEAD_ONE_TICK,
    /** 按解算出的飞行 tick 数叠加目标速度（用于抛物线弹道）。 */
    LEAD_BY_FLIGHT
}
