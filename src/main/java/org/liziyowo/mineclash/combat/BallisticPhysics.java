package org.liziyowo.mineclash.combat;

/**
 * 弹体在空中的离散运动参数。
 *
 * @param gravity                    重力（格 / tick²）
 * @param horizontalDrag             水平方向每 tick 保留的速度比例
 * @param verticalDrag               竖直方向每 tick 保留的速度比例
 * @param gravityBeforeVerticalDrag  是否先扣重力再乘竖直阻力
 *                                   （LivingEntity 为 true，原版抛射物为 false）
 */
public record BallisticPhysics(
        double gravity,
        double horizontalDrag,
        double verticalDrag,
        boolean gravityBeforeVerticalDrag
) {
    public BallisticPhysics {
        if (!Double.isFinite(gravity) || gravity <= 0.0D) {
            throw new IllegalArgumentException("gravity must be positive");
        }
        validateDrag(horizontalDrag, "horizontalDrag");
        validateDrag(verticalDrag, "verticalDrag");
    }

    /** 原版 ThrowableProjectile / Arrow 的空气模型：先乘阻力，再扣重力。 */
    public static BallisticPhysics projectile(double gravity, double airResistance) {
        return new BallisticPhysics(gravity, airResistance, airResistance, false);
    }

    /** LivingEntity 在空中的默认运动模型：水平 0.91、竖直 0.98，先扣重力再乘竖直阻力。 */
    public static BallisticPhysics living(double gravity) {
        return new BallisticPhysics(gravity, 0.91D, 0.98D, true);
    }

    private static void validateDrag(double drag, String name) {
        if (!Double.isFinite(drag) || drag <= 0.0D || drag > 1.0D) {
            throw new IllegalArgumentException(name + " must be in (0, 1]");
        }
    }
}
