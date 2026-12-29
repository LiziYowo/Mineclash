package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import org.liziyowo.mineclash.card.CardDeployment;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.warden.WardenAi;
import org.liziyowo.mineclash.effect.RageEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class MobMixin {

    /** 单个服务端 tick 内最多补跑几次 goal tick（防御高等级倍率把状态机冲过去）。 */
    private static final int MAX_EXTRA_AI_TICKS = 4;

    @Inject(method = "serverAiStep()V", at = @At("HEAD"), cancellable = true)
    private void mineclash$disableAi(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (StatusEffectUtils.isStunned(self) || StatusEffectUtils.isFrozen(self)
                || CardDeployment.isDeploying(self)) {
            ci.cancel();
        }
    }

    @Unique
    private double mineclash$rageTickDebt;

    @Inject(method = "serverAiStep()V", at = @At("TAIL"))
    private void mineclash$hasteAi(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        double extraPerTick = RageEffect.multiplier(self) - 1D;
        if (extraPerTick <= 0D) {
            this.mineclash$rageTickDebt = 0D;
            return;
        }
        // 上限同时约束「单 tick 补偿次数」与「欠账堆积」，避免高等级时一次补太多把状态机冲过去
        this.mineclash$rageTickDebt = Math.min(this.mineclash$rageTickDebt + extraPerTick, MAX_EXTRA_AI_TICKS);
        int extraTicks = (int) this.mineclash$rageTickDebt;
        this.mineclash$rageTickDebt -= extraTicks;
        for (int i = 0; i < extraTicks; i++) {
            // 顺序沿用 Mob#serverAiStep：先 goal，再这些 mob 自己的 tick 逻辑
            self.goalSelector.tickRunningGoals(true);
            ((MobInvoker) self).mineclash$customServerAiStep();
        }
    }
}
