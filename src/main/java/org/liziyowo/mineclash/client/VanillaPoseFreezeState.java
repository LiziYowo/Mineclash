package org.liziyowo.mineclash.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.mixins.AnimationStateMixin;
import org.liziyowo.mineclash.mixins.VanillaPoseFreezeMixin;

/**
 * 原版动画定格的跨 mixin 共享状态：{@link VanillaPoseFreezeMixin} 在渲染期钳制实体的
 * 姿势输入，{@link AnimationStateMixin} 在解除当帧补偿 {@code AnimationState} 的时钟基准。
 */
public final class VanillaPoseFreezeState {

    /** 每实体的定格快照。 */
    public static final class PoseLock {
        public float limbSwing;
        public float limbSwingAmount;
        public float ageInTicks;
        public boolean captured;

        public void capture(float limbSwing, float limbSwingAmount, float ageInTicks) {
            this.limbSwing = limbSwing;
            this.limbSwingAmount = limbSwingAmount;
            this.ageInTicks = ageInTicks;
            this.captured = true;
        }
    }

    /**
     * 解除定格当帧置 {@code TRUE}，让 {@code AnimationState} 把时钟基准拨到当前时刻，
     * 避免恢复时快进整段定格时长。仅客户端渲染路径置位，服务端恒为空，无副作用。
     */
    public static final ThreadLocal<Boolean> RESUME_CONTEXT = new ThreadLocal<>();

    private static final Map<LivingEntity, PoseLock> LOCKS = new WeakHashMap<>();

    private VanillaPoseFreezeState() {
    }

    public static PoseLock get(LivingEntity entity) {
        return LOCKS.get(entity);
    }

    public static PoseLock create(LivingEntity entity) {
        PoseLock lock = new PoseLock();
        LOCKS.put(entity, lock);
        return lock;
    }

    public static void remove(LivingEntity entity) {
        LOCKS.remove(entity);
    }

    public static void clearResume() {
        RESUME_CONTEXT.remove();
    }
}
