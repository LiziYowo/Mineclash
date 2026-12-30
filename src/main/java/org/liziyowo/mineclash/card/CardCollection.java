package org.liziyowo.mineclash.card;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.network.SyncCardCollectionPayload;
import org.liziyowo.mineclash.network.SyncCardDeckPayload;
import org.liziyowo.mineclash.network.SyncEvolutionCyclesPayload;
import org.liziyowo.mineclash.network.SyncElixirPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 玩家卡牌收藏与出战牌组的唯一入口。
 *
 * <p>卡牌解锁相关的入口集中在这里：{@link #isUnlocked} 查询、{@link #unlock} /
 * {@link #lock} 修改收藏。当前为测试阶段，{@link #TEST_ALL_UNLOCKED} 为 true，
 * 所有已定义卡牌都视为已解锁；接入正式获取系统时把它改为 false，再通过解锁入口写入收藏。</p>
 */
public final class CardCollection {
    /** 圣水上限，与皇室战争的 10 格圣水条一致。 */
    public static final int ELIXIR_MAX = 10;

    /** 每恢复 1 点圣水需要的 tick 数（56 tick ≈ 2.8 秒）。 */
    public static final int ELIXIR_REGEN_TICKS = 56;

    /** 服务端更新并同步圣水的间隔（tick）。 */
    private static final int ELIXIR_UPDATE_INTERVAL = 4;

    /** 测试阶段：所有卡牌默认解锁。 */
    public static final boolean TEST_ALL_UNLOCKED = true;

    private CardCollection() {
    }

    public static CardProfile profile(Player player) {
        return player.getData(CardAttachments.CARD_PROFILE.get());
    }

    /** 卡牌是否存在且已解锁。 */
    public static boolean isUnlocked(Player player, ResourceLocation cardId) {
        if (CardDefinitions.cardOrNull(cardId) == null) return false;
        return TEST_ALL_UNLOCKED || profile(player).unlocked().contains(cardId);
    }

    /** 解锁入口；返回收藏是否发生变化。测试阶段仍会记录，但查询结果不受影响。 */
    public static boolean unlock(Player player, ResourceLocation cardId) {
        if (player.level().isClientSide) return false;
        if (CardDefinitions.cardOrNull(cardId) == null) return false;
        CardProfile current = profile(player);
        CardProfile updated = current.withUnlocked(cardId);
        if (updated == current) return false;
        player.setData(CardAttachments.CARD_PROFILE.get(), updated);
        if (player instanceof ServerPlayer serverPlayer) syncCollection(serverPlayer);
        return true;
    }

    /** 锁定入口；若该卡在出战牌组中会同时移除并同步客户端。 */
    public static boolean lock(ServerPlayer player, ResourceLocation cardId) {
        CardProfile current = profile(player);
        CardProfile updated = current.withoutUnlocked(cardId);
        boolean inDeck = current.deck().contains(cardId);
        if (inDeck) {
            updated = updated.withDeck(current.deck().stream().filter(id -> !id.equals(cardId)).toList());
        }
        if (updated == current) return false;
        player.setData(CardAttachments.CARD_PROFILE.get(), updated);
        syncCollection(player);
        if (inDeck) syncDeck(player);
        return true;
    }

    /** 已解锁卡牌；测试阶段返回全部已定义卡牌。 */
    public static Set<ResourceLocation> unlockedCards(Player player) {
        if (TEST_ALL_UNLOCKED) return Set.copyOf(CardDefinitions.activeCards().keySet());
        return profile(player).unlocked();
    }

    /** Temporarily missing partner cards stay in the save. Do not send unusable slots to a solo client. */
    private static boolean dormant(ResourceLocation id) {
        return (id.getNamespace().equals("clashspell") || id.getNamespace().equals("royalespells"))
                && CardDefinitions.cardOrNull(id)==null;
    }

    public static List<ResourceLocation> deck(Player player) {
        var deck = profile(player).deck();
        for (var id : deck) {
            if (dormant(id)) return deck.stream().filter(c -> !dormant(c)).toList();
        }
        return deck;
    }

    /** 该卡在当前牌组中的位置；不在牌组中时为 -1。 */
    public static int deckSlot(Player player, ResourceLocation cardId) {
        return deck(player).indexOf(cardId);
    }

    public static CardSlotType slotType(Player player, ResourceLocation cardId) {
        int slot = deckSlot(player, cardId);
        return slot < 0 ? CardSlotType.NORMAL : CardDeckRules.slotType(player, slot);
    }

    public static int evolutionCycles(Player player, ResourceLocation cardId) {
        return profile(player).evolutionCycles(cardId);
    }

    public static Map<ResourceLocation, Integer> evolutionCycles(Player player) {
        return profile(player).evolutionCycles();
    }

    /** 记录一次成功出牌后的觉醒循环变化；不满足栏位条件时不推进。 */
    public static void recordEvolutionPlay(ServerPlayer player, ResourceLocation cardId, boolean evolved,
                                          boolean eligible) {
        if (!eligible) return;
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null || definition.evolution().isEmpty()) return;
        int required = definition.evolution().get().cycles();
        Map<ResourceLocation, Integer> cycles = new HashMap<>(profile(player).evolutionCycles());
        if (evolved) {
            cycles.remove(cardId);
        } else {
            int next = Math.min(required, cycles.getOrDefault(cardId, 0) + 1);
            if (next > 0) cycles.put(cardId, next);
        }
        player.setData(CardAttachments.CARD_PROFILE.get(), profile(player).withEvolutionCycles(cycles));
        syncEvolutionCycles(player);
    }

    public static void resetEvolutionCycles(ServerPlayer player) {
        player.setData(CardAttachments.CARD_PROFILE.get(), profile(player).withEvolutionCycles(Map.of()));
        syncEvolutionCycles(player);
    }

    public static void syncEvolutionCycles(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncEvolutionCyclesPayload(evolutionCycles(player)));
    }

    /** 卡牌当前等级。卡牌等级系统尚未接入，先使用稀有度下限。 */
    public static int level(Player player, ResourceLocation cardId) {
        var entry=org.liziyowo.mineclash.api.HandPartner.card(cardId);
        if (entry!=null && player instanceof ServerPlayer server) return entry.level().applyAsInt(server);
        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition==null) return 1;
        int base=CardDefinitions.rarity(definition).minLevel();
        if (player instanceof ServerPlayer server)
            return org.liziyowo.mineclash.api.HandPartner.nativeLevel(server,cardId,base);
        return base;
    }

    public static double elixir(Player player) {
        return profile(player).elixir();
    }

    public static boolean hasElixir(Player player, int cost) {
        return cost <= 0 || profile(player).elixir() + 1.0E-6D >= cost;
    }

    /** 扣除圣水并同步；不足时返回 false 且不修改数据。 */
    public static boolean spendElixir(ServerPlayer player, int cost) {
        if (cost <= 0) return true;
        CardProfile current = profile(player);
        if (current.elixir() + 1.0E-6D < cost) return false;
        player.setData(CardAttachments.CARD_PROFILE.get(), current.withElixir(current.elixir() - cost));
        syncElixir(player);
        return true;
    }

    /** 仅供测试命令/调试接口设置圣水。 */
    public static void setElixir(ServerPlayer player, double value) {
        CardProfile current = profile(player);
        player.setData(CardAttachments.CARD_PROFILE.get(), current.withElixir(value));
        syncElixir(player);
    }

    /** 每个服务端 tick 调用；按较长间隔累计恢复并同步客户端。 */
    public static void tickElixir(ServerPlayer player) {
        if (!player.isAlive() || player.tickCount % ELIXIR_UPDATE_INTERVAL != 0) return;
        CardProfile current = profile(player);
        if (current.elixir() >= ELIXIR_MAX) return;
        double next = Math.min(ELIXIR_MAX,
                current.elixir() + ELIXIR_UPDATE_INTERVAL / (double) ELIXIR_REGEN_TICKS);
        player.setData(CardAttachments.CARD_PROFILE.get(), current.withElixir(next));
        syncElixir(player);
    }

    /** 整组替换出战牌组；要求每张卡都已解锁、没有重复且不超过槽位数。 */
    public static boolean setDeck(ServerPlayer player, List<ResourceLocation> requested) {
        List<ResourceLocation> next = sanitizeDeck(player, requested);
        if (next == null) return false;
        player.setData(CardAttachments.CARD_PROFILE.get(), profile(player).withDeck(next));
        syncDeck(player);
        return true;
    }

    /** 设置单个槽位（从 0 开始）。只能追加或替换，不能跳槽。 */
    public static boolean setDeckSlot(ServerPlayer player, int slot, ResourceLocation cardId) {
        if (slot < 0 || slot >= CardDeckRules.cardSlots(player) || !isUnlocked(player, cardId)) return false;
        List<ResourceLocation> current = new ArrayList<>(deck(player));
        if (slot > current.size()) return false;
        if (current.contains(cardId) && (slot >= current.size() || !current.get(slot).equals(cardId))) {
            return false;
        }
        if (slot == current.size()) {
            current.add(cardId);
        } else {
            current.set(slot, cardId);
        }
        return setDeck(player, current);
    }

    public static boolean clearDeck(ServerPlayer player) {
        return setDeck(player, List.of());
    }

    public static void resetDeck(ServerPlayer player) {
        player.setData(CardAttachments.CARD_PROFILE.get(), profile(player).withDeck(defaultDeck(player)));
        syncDeck(player);
    }

    /** 登录时补上默认牌组并清理已不存在的卡，随后把牌组同步给客户端。 */
    public static void initializeOnLogin(ServerPlayer player) {
        CardProfile current = profile(player);
        CardProfile migrated = current.resolveRenames(id -> CardDefinitions.cardOrNull(id)!=null);
        if (migrated != current) {
            player.setData(CardAttachments.CARD_PROFILE.get(), migrated);
            current = migrated;
        }
        CardProfile updated = current;
        if (!current.deckInitialized()) {
            updated = current.withDeck(defaultDeck(player));
        } else {
            List<ResourceLocation> cleaned = new ArrayList<>();
            for (ResourceLocation cardId : current.deck()) {
                if (cleaned.size() >= CardDeckRules.cardSlots(player)) break;
                if ((dormant(cardId) || isUnlocked(player, cardId)) && !cleaned.contains(cardId)) cleaned.add(cardId);
            }
            if (!cleaned.equals(current.deck())) updated = current.withDeck(cleaned);
        }
        if (updated != current) player.setData(CardAttachments.CARD_PROFILE.get(), updated);
        syncDeck(player);
        syncElixir(player);
        syncCollection(player);
    }

    public static void syncDeck(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncCardDeckPayload(deck(player)));
    }

    public static void syncElixir(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncElixirPayload(elixir(player)));
    }

    /** 同步已解锁卡牌集合；测试阶段 {@link #TEST_ALL_UNLOCKED} 为 true 时包含全部已定义卡牌。 */
    public static void syncCollection(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncCardCollectionPayload(unlockedCards(player)));
        org.liziyowo.mineclash.network.SyncHandStatePayload.refresh(player);
    }

    /** 默认牌组：已解锁卡牌按稀有度下限、id 排序后取前 9 张。 */
    public static List<ResourceLocation> defaultDeck(Player player) {
        return CardDeckEditing.defaultDeck(unlockedCards(player), CardDeckRules.cardSlots(player));
    }

    private static @Nullable List<ResourceLocation> sanitizeDeck(Player player, List<ResourceLocation> requested) {
        if (requested.size() > CardDeckRules.cardSlots(player)) return null;
        List<ResourceLocation> result = new ArrayList<>(requested.size());
        for (ResourceLocation cardId : requested) {
            if (cardId == null || result.contains(cardId) || !isUnlocked(player, cardId)) return null;
            result.add(cardId);
        }
        return List.copyOf(result);
    }
}
