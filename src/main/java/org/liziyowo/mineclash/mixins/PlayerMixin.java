package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 晕眩 / 冰冻期间禁止玩家造成近战伤害。
 *
 * <p>这里是服务端的最终防线：无论攻击请求来自客户端交互包、其他模组还是 AI，
 * 只要玩家身上带着晕眩或冰冻，{@code Player#attack} 一律拦住。客户端的输入屏蔽
 * 见 {@code MinecraftMixin}。</p>
 */
@Mixin(Player.class)
public class PlayerMixin {

    @Inject(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void mineclash$blockAttack(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (StatusEffectUtils.isStunned(self) || StatusEffectUtils.isFrozen(self)) {
            ci.cancel();
        }
    }
}
