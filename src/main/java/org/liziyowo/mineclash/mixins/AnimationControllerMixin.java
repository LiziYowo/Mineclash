package org.liziyowo.mineclash.mixins;

import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.CRVisualState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * 冰冻 / 晕眩时把 GeckoLib 动画定格在效果开始那一帧，结束后从中断处无缝续播
 * （而非取消整个 {@code process}，那会让模型退回从未动画的初始姿势）。
 *
 * <p>动画相对进度由 {@code max(seekTime - tickOffset, 0)} 得出，故"暂停"等价于让
 * {@code seekTime} 恒定。据此：效果开始帧记录 {@code seekTime}，期间钳制传入值
 * （每帧仍照常采样该帧骨骼）、拦截 {@code setAnimation} 防止动画被状态变化切走、
 * 解除时前移 {@code tickOffset} 补回暂停跨度，避免恢复时瞬间播完 / 跳帧。</p>
 */
@Mixin(value = AnimationController.class, remap = false)
public abstract class AnimationControllerMixin {

    @Shadow(remap = false)
    protected GeoAnimatable animatable;

    @Shadow(remap = false)
    protected double tickOffset;

    @Unique
    private boolean mineclash$holding;

    /** 效果开始那一刻的 seekTime，定格期间每帧都返回它。 */
    @Unique
    private double mineclash$heldSeekTime;

    @ModifyVariable(method = "process", at = @At("HEAD"), argsOnly = true, index = 5)
    private double mineclash$freezeAnimationTime(double seekTime) {
        if (!(this.animatable instanceof LivingEntity living)) {
            return seekTime;
        }
        boolean holding = CRVisualState.isFrozen(living) || CRVisualState.isStunned(living);
        if (holding) {
            if (!this.mineclash$holding) {
                this.mineclash$holding = true;
                this.mineclash$heldSeekTime = seekTime;
            }
            return this.mineclash$heldSeekTime;
        }
        if (this.mineclash$holding) {
            this.mineclash$holding = false;
            // 时间基准前移暂停跨度：恢复帧的 adjustedTick 回到定格帧，无缝续播
            this.tickOffset += seekTime - this.mineclash$heldSeekTime;
        }
        return seekTime;
    }

    @Inject(method = "setAnimation", at = @At("HEAD"), cancellable = true)
    private void mineclash$holdCurrentAnimation(RawAnimation rawAnimation, CallbackInfo ci) {
        // 定格期间：状态变化不应让动画被切走，否则定格帧就丢了
        if (this.mineclash$holding) {
            ci.cancel();
        }
    }

    /**
     * 狂暴：把控制器推进的动画时间整体乘上倍率（1.3×，对应 +30% 速度）。
     *
     * <p>真正控制动画快慢的是 {@code adjustTick(double)} —— {@code process} 里每一次采样都先经它算出
     * 「动画时间 = speedModifier · max(seekTime − tickOffset, 0)」，再拿去查关键帧。直接缩放它的返回值，
     * 等价于把所有动画（待机 / 行走 / 攻击 / 过渡）整体加速，不跳帧、不累积误差，
     * 效果消失后自然回到原速（无需像定格那样补 {@code tickOffset}）。</p>
     *
     * <p>判定用 {@link CRVisualState#isRaged} 而非 {@link RageEffect#multiplier}：前者读实体数据
     * {@code RAGE_FLAG}（由 {@code LivingEntityMixin} 按服务端 {@code hasEffect(CREffects.RAGE)} 写入并随
     * 实体数据同步），与紫罩色 / 渲染放大同源、客户端必定一致；后者走客户端 activeEffects 药水表（靠
     * MobEffect 数据包同步），链路不同可能为空，导致动画加速被静默跳过。</p>
     *
     * <p>挂在这里而不是逐个 {@code registerControllers} 里设 {@code setAnimationSpeedHandler}，
     * 是因为大量子类会重写控制器注册，集中在一处才能覆盖到全部生物。</p>
     */
    @Inject(method = "adjustTick", at = @At("RETURN"), cancellable = true)
    private void mineclash$rageAnimationSpeed(CallbackInfoReturnable<Double> cir) {
        if (this.animatable instanceof LivingEntity living && CRVisualState.isRaged(living)) {
            cir.setReturnValue(cir.getReturnValue() * 1.3D);
        }
    }
}
