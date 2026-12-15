package org.liziyowo.mineclash.mixins;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import org.liziyowo.mineclash.client.VanillaPoseFreezeState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 配合 {@link VanillaPoseFreezeMixin} 让原版 {@code AnimationState} 动画（监守者咆哮/攻击等）
 * 无缝续播：定格期间时钟停走、{@code lastTime} 也停在定格时刻，直接解除会把整段时长一次性
 * 加进 {@code accumulatedTime} 造成快进。故在解除定格的当帧
 * （{@link VanillaPoseFreezeState#RESUME_CONTEXT} 置位时）把 {@code lastTime} 拨到当前，
 * 使当帧时间增量为零。
 *
 * <p>该上下文仅客户端渲染路径会置位，服务端无副作用。</p>
 */
@Mixin(AnimationState.class)
public abstract class AnimationStateMixin {

    @Shadow
    private long lastTime;

    @Inject(method = "updateTime(FF)V", at = @At("HEAD"))
    private void mineclash$resumeAfterPoseFreeze(float ageInTicks, float speed, CallbackInfo ci) {
        if (this.lastTime != Long.MAX_VALUE
                && Boolean.TRUE.equals(VanillaPoseFreezeState.RESUME_CONTEXT.get())) {
            // 与 vanilla 同一换算：tick → 毫秒
            this.lastTime = Mth.lfloor((double) (ageInTicks * 1000.0F / 20.0F));
        }
    }
}
