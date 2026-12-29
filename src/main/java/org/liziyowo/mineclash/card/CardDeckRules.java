package org.liziyowo.mineclash.card;

import net.minecraft.world.entity.player.Player;

/**
 * 牌组槽位数量和卡槽类型的集中规则。
 *
 * <p>目前默认牌组 9 个卡槽：前 3 个依次是觉醒栏、万能栏、英雄栏，其余为普通栏。
 * 觉醒栏位数量与卡槽总数以后由玩家天赋决定，天赋系统尚未接入；这里集中保留
 * 按玩家查询入口，后续只需替换这些方法，不需要在牌组校验、出牌和 HUD 里到处改常量。</p>
 */
public final class CardDeckRules {
    public static final int DEFAULT_CARD_SLOTS = 9;
    public static final int DEFAULT_EVOLUTION_SLOTS = 1;
    public static final int DEFAULT_WILD_SLOTS = 1;
    public static final int DEFAULT_HERO_SLOTS = 1;
    /** 预留一个比当前默认值更大的网络/命令上限，避免天赋接入时再改协议边界。 */
    public static final int MAX_CARD_SLOTS = 16;

    private CardDeckRules() {
    }

    /** 卡槽总数；未来接入天赋后按玩家返回。 */
    public static int cardSlots(Player player) {
        return DEFAULT_CARD_SLOTS;
    }

    /** 觉醒栏位数量；未来由玩家天赋解锁/增加。 */
    public static int evolutionSlots(Player player) {
        return DEFAULT_EVOLUTION_SLOTS;
    }

    public static int wildSlots(Player player) {
        return DEFAULT_WILD_SLOTS;
    }

    public static int heroSlots(Player player) {
        return DEFAULT_HERO_SLOTS;
    }

    public static CardSlotType slotType(Player player, int slot) {
        return slotType(slot, cardSlots(player), evolutionSlots(player), wildSlots(player), heroSlots(player));
    }

    /** 纯计算版本，便于测试和未来天赋规则复用。 */
    public static CardSlotType slotType(int slot, int totalSlots, int evolutionSlots, int wildSlots, int heroSlots) {
        if (slot < 0 || slot >= totalSlots) return CardSlotType.NORMAL;
        if (slot < evolutionSlots) return CardSlotType.EVOLUTION;
        slot -= evolutionSlots;
        if (slot < wildSlots) return CardSlotType.WILD;
        slot -= wildSlots;
        if (slot < heroSlots) return CardSlotType.HERO;
        return CardSlotType.NORMAL;
    }
}
