package org.liziyowo.mineclash.mixins;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 取到 {@code Mob#customServerAiStep} 的调用权。
 *
 * <p>大量行为压根不走 Goal，而是写死在这个钩子里的：原版的恶魂蓄力、末影人搬方块、嗅探兽挖掘、
 * 坚守者技能冷却、雪傀儡铺雪，以及本模组的 {@code Bomber}（每 tick 采样目标速度）与
 * {@code KingTower}（出兵计时）。这些 protected 方法普通 mixin 类调不到，为了让它们也能被
 * 「额外 AI tick」加速，才需要这个 invoker。</p>
 */
@Mixin(Mob.class)
public interface MobInvoker {

    @Invoker("customServerAiStep")
    void mineclash$customServerAiStep();
}
