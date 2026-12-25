package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 晕眩 / 冰冻期间屏蔽本地玩家的左键行为。
 *
 * <p>{@code startAttack} 覆盖按下瞬间：攻击生物、开始挖掘以及挥臂动画；{@code continueAttack}
 * 覆盖按住时的挖掘推进。两者一起拦，客户端既不会发包，也不会出现挥手的动画残留；
 * 松开左键时仍然放行，保证正在进行的挖掘能正常中止。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mixin(Minecraft.class)
public class MinecraftMixin {

    @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
    private void mineclash$blockStartAttack(CallbackInfoReturnable<Boolean> cir) {
        if (mineclash$isPlayerLocked()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack(Z)V", at = @At("HEAD"), cancellable = true)
    private void mineclash$blockContinueAttack(boolean leftClick, CallbackInfo ci) {
        if (leftClick && mineclash$isPlayerLocked()) {
            ci.cancel();
        }
    }

    @Unique
    private static boolean mineclash$isPlayerLocked() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && (StatusEffectUtils.isStunned(player) || StatusEffectUtils.isFrozen(player));
    }
}
