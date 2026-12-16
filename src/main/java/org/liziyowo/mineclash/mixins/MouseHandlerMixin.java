package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@OnlyIn(Dist.CLIENT)
@Mixin(net.minecraft.client.MouseHandler.class)
public class MouseHandlerMixin {

    @Inject(method = "turnPlayer(D)V", at = @At("HEAD"), cancellable = true)
    private void mineclash$blockLook(double deltaTime, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && StatusEffectUtils.isStunned(player)) {
            ci.cancel();
        }
    }
}
