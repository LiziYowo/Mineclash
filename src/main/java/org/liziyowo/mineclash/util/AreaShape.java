package org.liziyowo.mineclash.util;

/**
 * 范围判定的几何形状。
 */
public enum AreaShape {
    /** 轴对齐立方体：各轴到目标碰撞箱最近点的距离均不超过半径。 */
    CUBE,
    /** 球体：到目标碰撞箱最近点的三维距离不超过半径。 */
    SPHERE,
    /** 圆柱体：水平到目标碰撞箱最近点的距离不超过半径，竖直距离不超过半高。 */
    CYLINDER
}
