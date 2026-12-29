package org.liziyowo.mineclash.card;

/** 牌组卡槽的功能类型。 */
public enum CardSlotType {
    /** 觉醒栏：卡牌可以在这里累计并触发觉醒。 */
    EVOLUTION,
    /** 万能栏：当前可承载觉醒形态，未来也用于英雄等其他形态。 */
    WILD,
    /** 英雄栏：预留给未来的英雄/精英形态。 */
    HERO,
    /** 普通栏：不承载觉醒形态。 */
    NORMAL;

    /** 当前是否允许触发觉醒形态。 */
    public boolean evolutionCapable() {
        return this == EVOLUTION || this == WILD;
    }
}
