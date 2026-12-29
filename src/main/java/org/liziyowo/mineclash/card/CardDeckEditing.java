package org.liziyowo.mineclash.card;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * 牌组编辑的纯数据操作。客户端界面用它计算点击后的新牌组，服务端仍会再次校验。
 */
public final class CardDeckEditing {
    private CardDeckEditing() {
    }

    /** 点击收藏卡牌：已在牌组中则移除，否则追加到下一个空位；牌组已满时返回 null。 */
    public static @Nullable List<ResourceLocation> toggle(List<ResourceLocation> deck,
                                                          ResourceLocation cardId, int slotLimit) {
        if (deck.contains(cardId)) return remove(deck, cardId);
        if (slotLimit <= 0 || deck.size() >= slotLimit) return null;
        List<ResourceLocation> next = new ArrayList<>(deck);
        next.add(cardId);
        return List.copyOf(next);
    }

    /**
     * 把卡牌放到指定卡槽。空牌组或尾部空位按追加处理；卡牌已在其他槽位时与目标槽位交换，
     * 放到当前末尾空位时则移动到牌组末尾。目标槽位不可达时返回 null。
     */
    public static @Nullable List<ResourceLocation> place(List<ResourceLocation> deck, int slot,
                                                          ResourceLocation cardId, int slotLimit) {
        if (slot < 0 || slot >= slotLimit || slot > deck.size()) return null;
        int existing = deck.indexOf(cardId);
        List<ResourceLocation> next = new ArrayList<>(deck);
        if (slot == next.size()) {
            if (existing >= 0) next.remove(existing);
            next.add(cardId);
            return List.copyOf(next);
        }
        if (existing == slot) return List.copyOf(deck);
        if (existing >= 0) {
            ResourceLocation displaced = next.get(slot);
            next.set(existing, displaced);
        }
        next.set(slot, cardId);
        return List.copyOf(next);
    }

    public static List<ResourceLocation> removeAt(List<ResourceLocation> deck, int slot) {
        if (slot < 0 || slot >= deck.size()) return List.copyOf(deck);
        List<ResourceLocation> next = new ArrayList<>(deck);
        next.remove(slot);
        return List.copyOf(next);
    }

    public static List<ResourceLocation> remove(List<ResourceLocation> deck, ResourceLocation cardId) {
        if (!deck.contains(cardId)) return List.copyOf(deck);
        List<ResourceLocation> next = new ArrayList<>(deck);
        next.remove(cardId);
        return List.copyOf(next);
    }

    /** Only used for first login and explicit resets. Never reshuffle a saved deck to add an integration. */
    public static List<ResourceLocation> defaultDeck(Set<ResourceLocation> unlocked, int slotLimit) {
        if (slotLimit <= 0) return List.of();
        var starter = org.liziyowo.mineclash.api.HandPartner.starter();
        if (starter.size()==slotLimit && unlocked.containsAll(starter)
                && starter.stream().distinct().count()==slotLimit
                && starter.stream().allMatch(id -> CardDefinitions.cardOrNull(id)!=null)) return starter;
        return unlocked.stream()
                .filter(cardId -> CardDefinitions.cardOrNull(cardId) != null)
                .sorted(Comparator
                        .comparingInt((ResourceLocation id) ->
                                CardDefinitions.rarity(CardDefinitions.cardOrNull(id)).minLevel())
                        .thenComparing(ResourceLocation::toString))
                .limit(slotLimit)
                .toList();
    }
}
