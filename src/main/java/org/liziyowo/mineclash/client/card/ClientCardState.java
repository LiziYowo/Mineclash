package org.liziyowo.mineclash.client.card;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.card.CardEvolution;
import org.liziyowo.mineclash.card.CardCollection;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 客户端临时的卡牌模式状态。牌组由服务端同步，选中槽位与是否处于卡牌模式只影响本地输入和 HUD。
 */
public final class ClientCardState {
    private static List<ResourceLocation> deck = List.of();
    private static Set<ResourceLocation> unlocked = Set.of();
    private static int selectedSlot;
    private static int deckRevision;
    private static boolean active;
    private static double elixir;
    private static final Map<ResourceLocation, Integer> cooldowns = new HashMap<>();
    private static final Map<ResourceLocation, Integer> evolutionCycles = new HashMap<>();

    private ClientCardState() {
    }

    public static void setDeck(List<ResourceLocation> newDeck) {
        deck = List.copyOf(newDeck);
        deckRevision++;
        clampSelected();
    }

    public static List<ResourceLocation> deck() {
        return deck;
    }

    /** 每次收到服务端牌组都会递增，用于界面发现自己与服务器不一致时回退。 */
    public static int deckRevision() {
        return deckRevision;
    }

    public static void setUnlocked(Set<ResourceLocation> newUnlocked) {
        unlocked = Set.copyOf(newUnlocked);
    }

    public static Set<ResourceLocation> unlockedCards() {
        return unlocked;
    }

    public static boolean isUnlocked(ResourceLocation cardId) {
        return unlocked.contains(cardId);
    }

    public static double elixir() {
        return elixir;
    }

    public static void setElixir(double value) {
        if (!Double.isFinite(value)) value = 0.0D;
        elixir = Math.max(0.0D, Math.min(CardCollection.ELIXIR_MAX, value));
    }

    public static void setCooldowns(Map<ResourceLocation, Integer> remaining) {
        cooldowns.clear();
        remaining.forEach((cardId, ticks) -> {
            if (cardId != null && ticks != null && ticks > 0) {
                cooldowns.put(cardId, ticks);
            }
        });
    }

    public static int cooldownRemaining(ResourceLocation cardId) {
        return cooldowns.getOrDefault(cardId, 0);
    }

    public static void tickCooldowns() {
        if (cooldowns.isEmpty()) return;
        cooldowns.replaceAll((cardId, ticks) -> ticks - 1);
        cooldowns.values().removeIf(ticks -> ticks <= 0);
    }

    public static void setEvolutionCycles(Map<ResourceLocation, Integer> cycles) {
        evolutionCycles.clear();
        cycles.forEach((cardId, count) -> {
            if (cardId != null && count != null && count > 0) {
                evolutionCycles.put(cardId, Math.min(CardEvolution.MAX_CYCLES, count));
            }
        });
    }

    public static int evolutionCycles(ResourceLocation cardId) {
        return evolutionCycles.getOrDefault(cardId, 0);
    }

    public static boolean isActive() {
        return active;
    }

    public static int selectedSlot() {
        return selectedSlot;
    }

    public static @Nullable ResourceLocation selectedCard() {
        return selectedSlot >= 0 && selectedSlot < deck.size() ? deck.get(selectedSlot) : null;
    }

    /** 进入或离开卡牌模式。进入时从当前常规物品栏槽位开始选牌。 */
    public static void toggle() {
        if (active) {
            active = false;
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.isSpectator()) return;
        active = true;
        selectedSlot = Math.max(0, Math.min(minecraft.player.getInventory().selected, deck.size() - 1));
    }

    public static void setActive(boolean value) {
        active = value;
        if (value) clampSelected();
    }

    public static void selectSlot(int slot) {
        if (slot >= 0 && slot < deck.size()) {
            selectedSlot = slot;
        }
    }

    public static void cycle(int direction) {
        if (deck.isEmpty()) {
            selectedSlot = 0;
            return;
        }
        selectedSlot = Math.floorMod(selectedSlot + direction, deck.size());
    }

    public static void reset() {
        deck = List.of();
        unlocked = Set.of();
        deckRevision++;
        selectedSlot = 0;
        active = false;
        elixir = 0.0D;
        cooldowns.clear();
        evolutionCycles.clear();
    }

    private static void clampSelected() {
        selectedSlot = deck.isEmpty() ? 0 : Math.max(0, Math.min(selectedSlot, deck.size() - 1));
    }
}
