package org.liziyowo.mineclash.card;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.network.SyncCardCooldownsPayload;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 卡牌冷却的运行时表。使用服务器全局 tick 计数作为时间基准，不写入玩家存档；
 * 玩家退出时清理，服务器重启后冷却自然清空。
 */
public final class CardCooldowns {
    private static final Map<UUID, Map<ResourceLocation, Long>> READY_AT = new HashMap<>();

    private CardCooldowns() {
    }

    /** 距离可再次释放还需要多少 tick；已结束的条目会顺手清理。 */
    public static long remaining(ServerPlayer player, ResourceLocation cardId, long now) {
        Map<ResourceLocation, Long> cards = READY_AT.get(player.getUUID());
        if (cards == null) return 0L;
        Long readyAt = cards.get(cardId);
        if (readyAt == null) return 0L;
        if (readyAt <= now) {
            cards.remove(cardId);
            if (cards.isEmpty()) READY_AT.remove(player.getUUID());
            return 0L;
        }
        return readyAt - now;
    }

    public static void start(ServerPlayer player, ResourceLocation cardId, int cooldownTicks, long now) {
        if (cooldownTicks <= 0) return;
        READY_AT.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>())
                .put(cardId, now + cooldownTicks);
    }

    public static void clear(ServerPlayer player) {
        READY_AT.remove(player.getUUID());
    }

    /** 把当前所有生效的冷却剩余 tick 同步给客户端，供 HUD 绘制。 */
    public static void sync(ServerPlayer player) {
        Map<ResourceLocation, Long> cards = READY_AT.get(player.getUUID());
        Map<ResourceLocation, Integer> remaining = new HashMap<>();
        if (cards != null && !cards.isEmpty()) {
            long now = player.server.getTickCount();
            cards.forEach((cardId, readyAt) -> {
                long left = readyAt - now;
                if (left > 0) remaining.put(cardId, (int) Math.min(Integer.MAX_VALUE, left));
            });
        }
        PacketDistributor.sendToPlayer(player, new SyncCardCooldownsPayload(remaining));
    }
}
