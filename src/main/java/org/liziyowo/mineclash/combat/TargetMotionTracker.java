package org.liziyowo.mineclash.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 采样并平滑目标每 tick 的水平位移，用于远程攻击的提前量。
 */
public final class TargetMotionTracker {
    private static final double DEFAULT_SMOOTHING = 0.6D;

    private final double smoothing;
    @Nullable
    private LivingEntity trackedTarget;
    private double lastTargetX;
    private double lastTargetZ;
    private int lastSampleTick = -1;
    private double motionX;
    private double motionZ;

    public TargetMotionTracker() {
        this(DEFAULT_SMOOTHING);
    }

    public TargetMotionTracker(double smoothing) {
        if (smoothing < 0.0D || smoothing > 1.0D) {
            throw new IllegalArgumentException("smoothing must be in [0, 1]");
        }
        this.smoothing = smoothing;
    }

    public void sample(@Nullable LivingEntity target, int tickCount) {
        if (lastSampleTick == tickCount) {
            return;
        }
        lastSampleTick = tickCount;
        if (target == null || !target.isAlive()) {
            trackedTarget = null;
            motionX = 0.0D;
            motionZ = 0.0D;
            return;
        }
        double x = target.getX();
        double z = target.getZ();
        if (trackedTarget != target) {
            trackedTarget = target;
            motionX = 0.0D;
            motionZ = 0.0D;
        } else {
            motionX = motionX * smoothing + (x - lastTargetX) * (1.0D - smoothing);
            motionZ = motionZ * smoothing + (z - lastTargetZ) * (1.0D - smoothing);
        }
        lastTargetX = x;
        lastTargetZ = z;
    }

    /** 目标每 tick 的水平位移（格）。 */
    public Vec3 getMotion() {
        return new Vec3(motionX, 0.0D, motionZ);
    }
}
