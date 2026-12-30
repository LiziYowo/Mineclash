package org.liziyowo.mineclash.card;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.network.SyncCardDefinitionsPayload;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 卡牌与稀有度定义的数据包重载、同步入口。
 */
public final class CardDefinitionEvents {
    private static final Logger LOGGER = LogUtils.getLogger();

    private CardDefinitionEvents() {
    }

    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new CardReloadListener());
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncCardDefinitionsPayload payload = new SyncCardDefinitionsPayload(
                CardDefinitions.activeCards(), CardDefinitions.activeRarities());
        event.getRelevantPlayers().forEach(player -> {
            PacketDistributor.sendToPlayer(player, payload);
            CardCollection.syncCollection(player);
        });
    }

    private record CardFiles(Map<ResourceLocation, JsonElement> cards,
                             Map<ResourceLocation, JsonElement> rarities) {
    }

    /**
     * 一次扫描 {@code clash_card} 与 {@code clash_rarity}，两张表在同一个 apply 中替换，
     * 卡牌校验稀有度时能看到本次重载后的稀有度表。
     */
    private static final class CardReloadListener extends SimplePreparableReloadListener<CardFiles> {
        private static final Gson GSON = new GsonBuilder().create();

        @Override
        protected CardFiles prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
            Map<ResourceLocation, JsonElement> cards = new HashMap<>();
            Map<ResourceLocation, JsonElement> rarities = new HashMap<>();
            SimpleJsonResourceReloadListener.scanDirectory(
                    resourceManager, CardDefinitions.CARD_DIRECTORY, GSON, cards);
            SimpleJsonResourceReloadListener.scanDirectory(
                    resourceManager, CardDefinitions.RARITY_DIRECTORY, GSON, rarities);
            return new CardFiles(cards, rarities);
        }

        @Override
        protected void apply(CardFiles files, ResourceManager resourceManager, ProfilerFiller profiler) {
            Map<ResourceLocation, CardRarityDefinition> loadedRarities = new HashMap<>();
            files.rarities().forEach((id, json) -> {
                try {
                    loadedRarities.put(id, CardDefinitions.parseRarity(id, json));
                } catch (RuntimeException e) {
                    LOGGER.error("Failed to load Clash card rarity definition '{}'", id, e);
                }
            });
            loadedRarities.putIfAbsent(CardRarityDefinition.UNDEFINED_ID, CardRarityDefinition.UNDEFINED);

            Map<ResourceLocation, CardDefinition> loadedCards = new HashMap<>();
            files.cards().forEach((id, json) -> {
                try {
                    CardDefinition definition = CardDefinitions.parseCard(id, json);
                    if (!loadedRarities.containsKey(definition.rarity())) {
                        LOGGER.warn("Clash card '{}' references unknown rarity '{}', using undefined rarity",
                                id, definition.rarity());
                        definition = definition.withRarity(CardRarityDefinition.UNDEFINED_ID);
                    }
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(definition.unit())) {
                        throw new IllegalArgumentException("Unknown unit '" + definition.unit() + "'");
                    }
                    validateGroups(definition.deployment());
                    definition.deploySound().ifPresent(sound -> {
                        if (!BuiltInRegistries.SOUND_EVENT.containsKey(sound)) {
                            throw new IllegalArgumentException("Unknown deployment sound '" + sound + "'");
                        }
                    });
                    definition.evolution().flatMap(CardEvolution::deploy)
                            .ifPresent(CardReloadListener::validateGroups);
                    loadedCards.put(id, definition);
                } catch (RuntimeException e) {
                    LOGGER.error("Failed to load Clash card definition '{}'", id, e);
                }
            });

            org.liziyowo.mineclash.api.HandPartner.include(loadedCards);
            CardDefinitions.applyReload(loadedCards, loadedRarities);
        }

        private static void validateGroups(List<CardDeploymentGroup> groups) {
            for (CardDeploymentGroup group : groups) {
                if (!BuiltInRegistries.ENTITY_TYPE.containsKey(group.unit())) {
                    throw new IllegalArgumentException("Unknown unit '" + group.unit() + "'");
                }
                CardSummonEffect effect = group.summonEffect().orElse(null);
                if (effect == null) continue;
                effect.sound().ifPresent(sound -> {
                    if (!BuiltInRegistries.SOUND_EVENT.containsKey(sound)) {
                        throw new IllegalArgumentException("Unknown summon effect sound '" + sound + "'");
                    }
                });
                effect.evolvedSound().ifPresent(sound -> {
                    if (!BuiltInRegistries.SOUND_EVENT.containsKey(sound)) {
                        throw new IllegalArgumentException("Unknown evolved summon effect sound '" + sound + "'");
                    }
                });
            }
        }
    }
}
