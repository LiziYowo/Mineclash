package org.liziyowo.mineclash.client.renderer;

import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.liziyowo.mineclash.CRVisualState;

import java.util.Map;
import java.util.WeakHashMap;

@OnlyIn(Dist.CLIENT)
public final class RageOverlay {

    public static final int RAGE_ALPHA = 80;

    public static final int RAGE_R = 255, RAGE_G = 70, RAGE_B = 255;

    public static final float RAGE_FADE = 0.82F;

    private static final Map<LivingEntity, Float> ALPHA = new WeakHashMap<>();

    private RageOverlay() {
    }

    public static float alphaFor(LivingEntity entity) {
        if (entity.isInvisible()) {
            ALPHA.put(entity, 0F);
            return 0F;
        }
        boolean raging = CRVisualState.isRaged(entity);
        float a = ALPHA.getOrDefault(entity, 0F);
        if (raging) {
            a = 1F;
        } else if (a > 0F) {
            a *= RAGE_FADE;
            if (a < 0.02F) {
                a = 0F;
            }
        }
        ALPHA.put(entity, a);
        return a;
    }

    public static int color(float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(RAGE_ALPHA * alpha)));
        return FastColor.ARGB32.color(a, RAGE_R, RAGE_G, RAGE_B);
    }
}
