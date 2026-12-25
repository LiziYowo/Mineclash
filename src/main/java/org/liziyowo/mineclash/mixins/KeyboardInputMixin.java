package org.liziyowo.mineclash.mixins;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@OnlyIn(Dist.CLIENT)
@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {

    @Inject(method = "tick(ZF)V", at = @At("TAIL"))
    private void mineclash$blockMovement(boolean isMovingSlowly, float f, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !StatusEffectUtils.isStunned(player)) {
            return;
        }
        KeyboardInput self = (KeyboardInput) (Object) this;
        self.up = false;
        self.down = false;
        self.left = false;
        self.right = false;
        self.jumping = false;
        self.shiftKeyDown = false;
        self.forwardImpulse = 0.0F;
        self.leftImpulse = 0.0F;
    }
}
