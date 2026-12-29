package org.liziyowo.mineclash.card;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.liziyowo.mineclash.MineClash;

/** 玩家登录、重生与 tick 时的卡牌数据同步和圣水恢复。 */
@EventBusSubscriber(modid = MineClash.MODID)
public final class CardPlayerEvents {
    private CardPlayerEvents() {
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CardCollection.initializeOnLogin(player);
            CardCooldowns.sync(player);
            CardCollection.syncEvolutionCycles(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CardCasting.clear(player);
            CardCollection.syncCollection(player);
            CardCollection.syncDeck(player);
            CardCollection.syncElixir(player);
            CardCooldowns.sync(player);
            // 玩家重生视为新一局，清空所有卡牌的觉醒循环。
            CardCollection.resetEvolutionCycles(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CardCollection.tickElixir(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CardCooldowns.clear(player);
            CardCasting.clear(player);
        }
    }
}
