package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 玩家持有的卡牌收藏与出战牌组。
 *
 * <p>卡牌不再是物品，收藏与牌组都保存在玩家数据附件中。卡牌解锁状态与
 * 卡牌定义分离，定义被移除后残留的 id 会在登录时从牌组中清理。
 * {@code elixir} 是玩家当前的圣水值（0-10）。</p>
 */
public final class CardProfile {
    public static final Codec<CardProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().optionalFieldOf("unlocked", List.of())
                    .forGetter(profile -> List.copyOf(profile.unlocked)),
            ResourceLocation.CODEC.listOf().optionalFieldOf("deck", List.of())
                    .forGetter(CardProfile::deck),
            Codec.BOOL.optionalFieldOf("deck_initialized", false)
                    .forGetter(CardProfile::deckInitialized),
            Codec.DOUBLE.optionalFieldOf("elixir", 0.0D)
                    .forGetter(CardProfile::elixir),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.intRange(0, CardEvolution.MAX_CYCLES))
                    .optionalFieldOf("evolution_cycles", Map.<ResourceLocation, Integer>of())
                    .forGetter(CardProfile::evolutionCycles)
    ).apply(instance, CardProfile::fromCodec));

    private final Set<ResourceLocation> unlocked;
    private final List<ResourceLocation> deck;
    private final boolean deckInitialized;
    private final double elixir;
    private final Map<ResourceLocation, Integer> evolutionCycles;

    public CardProfile() {
        this(Set.of(), List.of(), false, 0.0D, Map.of());
    }

    private CardProfile(Set<ResourceLocation> unlocked, List<ResourceLocation> deck, boolean deckInitialized,
                        double elixir, Map<ResourceLocation, Integer> evolutionCycles) {
        this.unlocked = Set.copyOf(unlocked);
        this.deck = List.copyOf(deck);
        this.deckInitialized = deckInitialized;
        if (!Double.isFinite(elixir)) elixir = 0.0D;
        this.elixir = Math.max(0.0D, Math.min(CardCollection.ELIXIR_MAX, elixir));
        Map<ResourceLocation, Integer> cycles = new HashMap<>();
        evolutionCycles.forEach((cardId, value) -> {
            if (cardId != null && value != null) {
                int clamped = Math.min(CardEvolution.MAX_CYCLES, Math.max(0, value));
                if (clamped > 0) cycles.put(cardId, clamped);
            }
        });
        this.evolutionCycles = Map.copyOf(cycles);
    }

    private static CardProfile fromCodec(List<ResourceLocation> unlocked, List<ResourceLocation> deck,
                                         boolean deckInitialized, double elixir,
                                         Map<ResourceLocation, Integer> evolutionCycles) {
        return new CardProfile(new HashSet<>(unlocked), deck, deckInitialized, elixir, evolutionCycles);
    }

    /**
     * Resolve renamed base cards only after data packs are loaded. Respect custom definitions
     * that still use the old key. Preserve the first slot and the highest saved cycle on alias overlap.
     */
    public CardProfile resolveRenames(java.util.function.Predicate<ResourceLocation> available) {
        var mapped = new HashMap<ResourceLocation, ResourceLocation>();
        for (var alias : Map.of("barbarian", "barbarians", "elite_barbarian", "elite_barbarians",
                "elite_musketeer", "three_musketeers", "skeleton", "skeletons").entrySet()) {
            var from = ResourceLocation.fromNamespaceAndPath("mineclash",alias.getKey());
            var to = from.withPath(alias.getValue());
            if (!available.test(from) && available.test(to)
                    && (deck.contains(from) || unlocked.contains(from) || evolutionCycles.containsKey(from)))
                mapped.put(from,to);
        }
        if (mapped.isEmpty()) return this;
        var cards = new HashSet<ResourceLocation>();
        for (var id : unlocked) cards.add(mapped.getOrDefault(id,id));
        var slots = deck.stream().map(id -> mapped.getOrDefault(id,id)).distinct().toList();
        var cycles = new HashMap<ResourceLocation,Integer>();
        evolutionCycles.forEach((id,n) -> cycles.merge(mapped.getOrDefault(id,id),n,Math::max));
        return new CardProfile(cards,slots,deckInitialized,elixir,cycles);
    }

    public Set<ResourceLocation> unlocked() {
        return unlocked;
    }

    public List<ResourceLocation> deck() {
        return deck;
    }

    /** 是否已经发放过初始牌组；清空牌组后不会在下次登录时自动重新填充。 */
    public boolean deckInitialized() {
        return deckInitialized;
    }

    public double elixir() {
        return elixir;
    }

    public Map<ResourceLocation, Integer> evolutionCycles() {
        return evolutionCycles;
    }

    public int evolutionCycles(ResourceLocation cardId) {
        return evolutionCycles.getOrDefault(cardId, 0);
    }

    public CardProfile withUnlocked(ResourceLocation cardId) {
        if (unlocked.contains(cardId)) return this;
        Set<ResourceLocation> next = new HashSet<>(unlocked);
        next.add(cardId);
        return new CardProfile(next, deck, deckInitialized, elixir, evolutionCycles);
    }

    public CardProfile withoutUnlocked(ResourceLocation cardId) {
        if (!unlocked.contains(cardId)) return this;
        Set<ResourceLocation> next = new HashSet<>(unlocked);
        next.remove(cardId);
        return new CardProfile(next, deck, deckInitialized, elixir, evolutionCycles);
    }

    public CardProfile withDeck(List<ResourceLocation> newDeck) {
        return new CardProfile(unlocked, newDeck, true, elixir, evolutionCycles);
    }

    public CardProfile withElixir(double newElixir) {
        return new CardProfile(unlocked, deck, deckInitialized, newElixir, evolutionCycles);
    }

    public CardProfile withEvolutionCycles(Map<ResourceLocation, Integer> newCycles) {
        return new CardProfile(unlocked, deck, deckInitialized, elixir, newCycles);
    }
}
