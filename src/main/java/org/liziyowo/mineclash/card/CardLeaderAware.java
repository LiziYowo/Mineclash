package org.liziyowo.mineclash.card;

import net.minecraft.world.entity.Entity;

/**
 * 由需要记录卡牌部署队长的单位实现。部署组通过 {@code leader_group} 指定队长，
 * 卡牌生成完成后会调用此方法。
 */
public interface CardLeaderAware {
    void bindCardLeader(Entity leader);
}
