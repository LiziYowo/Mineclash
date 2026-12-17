package org.liziyowo.mineclash.client;

import org.jetbrains.annotations.Nullable;

/**
 * 原版模型的三个姿态输入。每次定格只拍一张快照，快照跟着客户端实体一起释放。
 * 同类生物会共用模型和渲染器，所以不能把这张快照放到模型、渲染器或静态实体 ID 表里。
 */
public record VanillaPoseFreezeState(float swing, float amount, float age) {
    /** 仅客户端的 LivingEntity 混入此接口。平时每个实体只多一个空引用。 */
    public interface Holder {
        @Nullable VanillaPoseFreezeState mineclash$pose();
        void mineclash$pose(@Nullable VanillaPoseFreezeState pose);
    }

    // AnimationState.updateTime 不接收实体参数。只在解冻后的第一次 setupAnim 内补偿时钟。
    private static final ThreadLocal<Boolean> RESUMING = new ThreadLocal<>();

    public static boolean resuming() {
        return Boolean.TRUE.equals(RESUMING.get());
    }

    public static void resume(Runnable setup) {
        if (resuming()) {
            setup.run();
            return;
        }

        RESUMING.set(Boolean.TRUE);
        try {
            setup.run();
        } finally {
            RESUMING.remove();
        }
    }
}
