package org.liziyowo.mineclash.card;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * 卡牌与卡牌稀有度定义表。
 *
 * <p>两类定义都由数据包提供：{@code clash_rarity} 决定等级上限与边框贴图，
 * {@code clash_card} 把卡牌 id 关联到实体与稀有度。服务端重载后通过
 * {@link org.liziyowo.mineclash.network.SyncCardDefinitionsPayload} 整表同步给客户端。</p>
 */
public final class CardDefinitions {
    public static final String CARD_DIRECTORY = "clash_card";
    public static final String RARITY_DIRECTORY = "clash_rarity";

    private static final Logger LOGGER = LogUtils.getLogger();

    private static volatile Map<ResourceLocation, CardDefinition> cards = Map.of();
    private static volatile Map<ResourceLocation, CardRarityDefinition> rarities = withUndefined(Map.of());

    private CardDefinitions() {
    }

    public static CardDefinition parseCard(ResourceLocation id, JsonElement json) {
        DataResult<CardDefinition> result = CardDefinition.CODEC.parse(JsonOps.INSTANCE, json);
        return result.result()
                .orElseThrow(() -> new IllegalArgumentException("Invalid Clash card definition " + id + ": " + result));
    }

    public static CardRarityDefinition parseRarity(ResourceLocation id, JsonElement json) {
        DataResult<CardRarityDefinition> result = CardRarityDefinition.CODEC.parse(JsonOps.INSTANCE, json);
        return result.result()
                .orElseThrow(() -> new IllegalArgumentException("Invalid Clash card rarity definition " + id + ": " + result));
    }

    /** 服务端数据包重载完成，两张表一起替换。 */
    public static void applyReload(Map<ResourceLocation, CardDefinition> loadedCards,
                                   Map<ResourceLocation, CardRarityDefinition> loadedRarities) {
        cards = Map.copyOf(loadedCards);
        rarities = withUndefined(loadedRarities);
        LOGGER.debug("Applied {} Clash card definitions and {} rarities", cards.size(), rarities.size());
    }

    /** 客户端收到服务端同步，整表替换。 */
    public static void applySync(Map<ResourceLocation, CardDefinition> syncedCards,
                                 Map<ResourceLocation, CardRarityDefinition> syncedRarities) {
        cards = Map.copyOf(syncedCards);
        rarities = withUndefined(syncedRarities);
    }

    public static @Nullable CardDefinition cardOrNull(ResourceLocation id) {
        return cards.get(id);
    }

    public static @Nullable CardRarityDefinition rarityOrNull(ResourceLocation id) {
        return rarities.get(id);
    }

    /** 卡牌引用的稀有度；稀有度未加载时回退到 {@link CardRarityDefinition#UNDEFINED}。 */
    public static CardRarityDefinition rarity(CardDefinition card) {
        return rarities.getOrDefault(card.rarity(), CardRarityDefinition.UNDEFINED);
    }

    public static Map<ResourceLocation, CardDefinition> activeCards() {
        return cards;
    }

    public static Map<ResourceLocation, CardRarityDefinition> activeRarities() {
        return rarities;
    }

    /** 保证 undefined 稀有度始终存在，供卡牌引用缺失稀有度时回退。 */
    private static Map<ResourceLocation, CardRarityDefinition> withUndefined(
            Map<ResourceLocation, CardRarityDefinition> source) {
        if (source.containsKey(CardRarityDefinition.UNDEFINED_ID)) {
            return Map.copyOf(source);
        }
        Map<ResourceLocation, CardRarityDefinition> merged = new HashMap<>(source);
        merged.put(CardRarityDefinition.UNDEFINED_ID, CardRarityDefinition.UNDEFINED);
        return Map.copyOf(merged);
    }
}
