package org.liziyowo.mineclash.entity.health;

import net.minecraft.world.damagesource.DamageSource;

/**
 * 一个可吸收伤害的生命层。
 */
public interface HealthLayer {
    HealthLayerType type();

    float amount();

    /** 该层自身的满值，例如护盾层的最大护盾值。 */
    float maxAmount();

    void setAmount(float amount);

    /** 当前是否存在有效层（用于 HUD 等级牌/护盾表现）。 */
    boolean isActive();

    /** 该层是否应参与 HUD 附加条显示（例如未觉醒的骷髅将军不显示护盾条）。 */
    boolean isHudVisible();

    boolean canBlock(DamageSource source);

    /** 越过本层剩余伤害是否继续传给下一层或本体生命。 */
    boolean passesExcess();

    void onBlock(DamageSource source);

    void onBreak(DamageSource source);
}
