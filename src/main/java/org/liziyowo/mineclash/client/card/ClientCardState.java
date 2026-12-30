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
    private static boolean items;
    private static ResourceLocation lastPlay;
    private static ResourceLocation pending;
    private static int pendingAge;
    private static boolean hasSnapshots;
    private static Map<ResourceLocation,Integer> levels = Map.of();
    private static int ranksVersion;
    private static boolean pendingSkill;
    private static int recoil;
    private static ResourceLocation deployed;
    private static float deployedYaw, deployedPitch;
    private static net.minecraft.world.phys.Vec3 deployedFrom;
    private static int denied;
    private static double elixir;
    private static final Map<ResourceLocation, Integer> cooldowns = new HashMap<>();
    private static final Map<ResourceLocation, Integer> evolutionCycles = new HashMap<>();

    private ClientCardState() {
    }

    public static void acknowledge(org.liziyowo.mineclash.network.SyncHandStatePayload reply) {
        hasSnapshots = true;
        lastPlay = reply.last().orElse(null);
        var used = reply.used().orElse(null);
        if (used == null) {
            ranksVersion++;
            levels = reply.levels();
        } else {
            if (used.equals(pending)) { pending = null; pendingAge = 0; }
            if (used.equals(selectedCard())) {
                if (reply.accepted()) deployed(used);
                else denied = 7;
            }
        }
    }

    static int ranksVersion() { return ranksVersion; }

    static int level(ResourceLocation id) {
        var value = levels.get(id);
        var player = Minecraft.getInstance().player;
        return value != null ? value : player == null ? 1 : CardCollection.level(player,id);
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
        if (!hasSnapshots && pending!=null && remaining.getOrDefault(pending,0)>0) {
            if (!pendingSkill && !org.liziyowo.mineclash.api.HandPartner.mirror(pending)) lastPlay=pending;
            deployed(pending);
            pending=null;
        }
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

    public static org.liziyowo.mineclash.card.CardPlay play(int slot) {
        Minecraft game=Minecraft.getInstance();
        if (game.player==null || slot<0 || slot>=deck.size())return null;
        ResourceLocation id=deck.get(slot);
        return org.liziyowo.mineclash.card.CardPlay.resolve(game.player,id,slot,evolutionCycles(id),lastPlay);
    }

    public static int cost(int slot){
        var move=play(slot);
        if(move!=null)return move.cost();
        if(slot<0||slot>=deck.size())return 0;
        var def=org.liziyowo.mineclash.card.CardDefinitions.cardOrNull(deck.get(slot));
        return def==null?0:def.elixirCost();
    }

    /** Only a server-confirmed play may become the target of a mirror. */
    public static boolean request(ResourceLocation id) {
        if (cooldownRemaining(id)>0 || (pendingAge>0&&id.equals(pending))) return false;
        var action=play(selectedSlot);
        if(action==null || elixir+.00001<action.cost()){
            denied=7;
            return false;
        }
        pending=id;
        pendingSkill=action.skill();
        pendingAge=10;
        return true;
    }

    private static void deployed(ResourceLocation card) {
        var player=Minecraft.getInstance().player;
        recoil=6;
        if (player==null) return;
        deployed=card;
        deployedFrom=player.position();
        deployedYaw=player.getYRot();
        deployedPitch=player.getXRot();
    }

    /** Do not draw a second ghost squad inside the real unit as it spawns. Re-aiming rearms immediately. */
    public static boolean waitForAim() {
        var player=Minecraft.getInstance().player;
        var id=selectedCard();
        if (id==null || player==null) return false;
        if (id.equals(pending)) return true;
        if (id.equals(deployed)) {
            if (Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot()-deployedYaw))<.14f
                    && Math.abs(player.getXRot()-deployedPitch)<.14f
                    && player.position().distanceToSqr(deployedFrom)<.0025) return true;
            deployed=null;
        }
        return false;
    }

    public static float failed() { return denied/7f; }
    public static float played() { return recoil/6f; }
    public static void tickCooldowns() {
        if(denied>0)denied--;
        if(recoil>0)recoil--;
        if(pendingAge>0&&--pendingAge==0)pending=null;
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

    /** The two selections are independent. Only focus determines where input is routed. */
    public static boolean cardsFocused() { return active && !items; }
    public static boolean itemsFocused() { return active && items; }

    public static void toggle() {
        Minecraft game=Minecraft.getInstance();
        if (game.player==null || game.player.isSpectator()) return;
        if (!active) setActive(true);
        else focusItems(!items);
    }

    static void focusItems(boolean value) {
        items=active && value;
        deployed=null;
    }

    public static void setActive(boolean value) {
        active=value;
        items=false;
        deployed=null;
        if (value) clampSelected();
    }

    public static void selectSlot(int slot) {
        if (slot >= 0 && slot < deck.size()) {
            selectedSlot = slot;
            deployed=null;
        }
    }

    public static void cycle(int direction) {
        if (deck.isEmpty()) {
            selectedSlot = 0;
            return;
        }
        selectedSlot = Math.floorMod(selectedSlot + direction, deck.size());
        deployed=null;
    }

    public static void reset() {
        deck = List.of();
        unlocked = Set.of();
        deckRevision++;
        selectedSlot = 0;
        active = items = false;
        hasSnapshots = false;
        levels = Map.of();
        ranksVersion++;
        lastPlay=null;pending=null;pendingSkill=false;
        deployed=null;deployedFrom=null;
        pendingAge=denied=recoil=0;
        elixir = 0.0D;
        cooldowns.clear();
        evolutionCycles.clear();
    }

    private static void clampSelected() {
        selectedSlot = deck.isEmpty() ? 0 : Math.max(0, Math.min(selectedSlot, deck.size() - 1));
    }
}
