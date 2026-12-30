package org.liziyowo.mineclash.card;

import net.minecraft.server.level.ServerPlayer;

/**
 * 由需要自定义卡牌登场行为的生物实现。卡牌成功放置、队长关系建立后会调用。
 *
 * <p>这是实体类自己的登场逻辑入口，不要求继承 {@code ClashMob}；原版或其他模组的
 * 生物如果需要自定义效果，也可以实现这个接口。没有实现该接口的生物不执行卡牌
 * 数据中的通用登场效果，但仍会正常生成并进入部署状态。</p>
 */
public interface CardSummonAware {
    /**
     * @param caster     打出卡牌的玩家
     * @param definition 该卡牌的定义
     * @param group      当前单位所属的部署组
     */
    void onCardSummoned(ServerPlayer caster, CardDefinition definition, CardDeploymentGroup group);
}
