package org.liziyowo.mineclash.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import org.liziyowo.mineclash.MineClash;

/**
 * MineClash 的自定义状态效果（{@link MobEffect}）注册表。
 */
public class CREffects {

    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MineClash.MODID);

    public static final RegistryObject<FreezeEffect> FREEZE =
            MOB_EFFECTS.register("freeze", FreezeEffect::new);

    public static final RegistryObject<StunEffect> STUN =
            MOB_EFFECTS.register("stun",StunEffect::new);

    public static final RegistryObject<RageEffect> RAGE =
            MOB_EFFECTS.register("rage", RageEffect::new);

    private CREffects() {
    }
}
