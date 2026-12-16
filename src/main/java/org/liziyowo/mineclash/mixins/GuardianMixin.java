package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.util.MobUtils;
import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.world.entity.monster.Guardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 晕眩的特别处理：打断守卫者 / 远古守卫者的蓄力攻击。
 *
 * <p>蓄力（以及蓄满后发射的激光）由 {@code Guardian$GuardianAttackGoal} 驱动：
 * {@code attackTime} 归零时调用 {@code setActiveAttackTarget} 开始蓄力，再经过
 * {@code getAttackDuration()} 个 tick 才结算伤害。默认晕眩只是暂停 AI 推进
 * （{@code MobMixin} 取消 {@code serverAiStep}），蓄力状态会被原样保留，
 * 看上去像「被晕住了还在蓄力」，解除后还会把这一发打完。</p>
 *
 * <p>因此在「晕眩中且正在蓄力」时调用 {@link MobUtils#interruptActions}：它会停止
 * 正在运行的目标 goal，而 {@code GuardianAttackGoal#stop} 内部会把 activeAttackTarget
 * 清零并清空目标，从而真正打断蓄力（同步数据变化同时让客户端收起光束）。远古守卫者
 * 继承 {@code Guardian} 且未覆写 {@code aiStep}，同样受此处注入影响。</p>
 */
@Mixin(Guardian.class)
public class GuardianMixin {

    @Inject(method = "aiStep()V", at = @At("HEAD"))
    private void mineclash$abortChargeWhenStunned(CallbackInfo ci) {
        Guardian self = (Guardian) (Object) this;
        if (self.hasActiveAttackTarget() && StatusEffectUtils.isStunned(self)) {
            MobUtils.interruptActions(self);
        }
    }
}
