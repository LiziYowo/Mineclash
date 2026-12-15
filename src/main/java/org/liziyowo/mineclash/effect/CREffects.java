package org.liziyowo.mineclash.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.liziyowo.mineclash.MineClash;

/**
 * MineClash 的自定义状态效果（{@link MobEffect}）注册表。
 */
public class CREffects {

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MineClash.MODID);

    public static final DeferredHolder<MobEffect, FreezeEffect> FREEZE =
            MOB_EFFECTS.register("freeze", FreezeEffect::new);

    public static final DeferredHolder<MobEffect, StunEffect> STUN =
            MOB_EFFECTS.register("stun",StunEffect::new);

    public static final DeferredHolder<MobEffect, RageEffect> RAGE =
            MOB_EFFECTS.register("rage", RageEffect::new);

    private CREffects() {
    }
}
