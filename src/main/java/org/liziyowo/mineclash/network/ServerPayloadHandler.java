package org.liziyowo.mineclash.network;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.card.CardCasting;
import org.liziyowo.mineclash.card.CardCollection;
import org.liziyowo.mineclash.unit.ClashUnit;

/** 调试棒只编辑刚刚右键打开的单位。打开界面和提交数值都由服务器核实。 */
public final class ServerPayloadHandler {
    private ServerPayloadHandler() {}

    // 交互事件和网络回调都在服务端主线程执行。仅保存标识，玩家离开后不会保留其世界。
    private static final Map<ServerPlayer, Edit> ACTIVE = new WeakHashMap<>();
    private static final int IDLE_LIMIT = 20 * 60;

    private record Edit(ResourceKey<Level> world, UUID mob, int opened) {
        boolean matches(ServerPlayer player, LivingEntity unit) {
            int elapsed = player.tickCount - opened;
            return elapsed >= 0 && elapsed <= IDLE_LIMIT && world.equals(player.level().dimension())
                    && mob.equals(unit.getUUID());
        }
    }

    private static boolean allowed(ServerPlayer player, LivingEntity unit) {
        LevelMode mode = CRLeveled.mode(unit);
        // 外部模组已写入实体属性。只改显示等级会使牌面与实际伤害不符。
        return (mode == LevelMode.NATIVE || mode == LevelMode.CARD)
                && player.isAlive() && !player.isSpectator() && (player.isCreative() || player.hasPermissions(2))
                && player.isHolding(Items.DEBUG_STICK) && player.level() == unit.level()
                && unit.isAlive() && player.canInteractWithEntity(unit, 1) && player.hasLineOfSight(unit);
    }

    public static void openEditor(ServerPlayer player, LivingEntity unit) {
        ACTIVE.remove(player);
        if (!allowed(player, unit)) return;
        remember(player, unit);
        PacketDistributor.sendToPlayer(player, new OpenMobEditorPayload(unit.getId()));
    }

    private static void remember(ServerPlayer player, LivingEntity unit) {
        ACTIVE.put(player, new Edit(player.level().dimension(), unit.getUUID(), player.tickCount));
    }

    public static void handleEditClashMob(EditClashMobPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        Edit edit = ACTIVE.get(player);
        if (edit == null || !(player.level().getEntity(payload.entityId()) instanceof LivingEntity unit)
                || !edit.matches(player, unit) || !allowed(player, unit)) return;
        if (payload.level() < CRLeveled.MIN_LEVEL || payload.level() > CRLeveled.MAX_LEVEL
                || payload.evolved() && payload.heroic()) return;
        ClashUnit clashUnit = ClashUnit.of(unit);
        if (clashUnit != null) {
            if (payload.evolved() && !clashUnit.evolvable() || payload.heroic() && !clashUnit.enableHeroic()) return;
            clashUnit.setEvolved(payload.evolved());
            clashUnit.setHeroic(payload.heroic());
        } else if (payload.evolved() || payload.heroic()) return;
        CRLeveled.set(unit, payload.level());
        remember(player, unit);
    }

    public static void handleCastCard(CastCardPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            boolean accepted = CardCasting.cast(player, payload.card());
            SyncHandStatePayload.result(player, payload.card(), accepted);
        }
    }

    public static void handleSetCardDeck(SetCardDeckPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (!CardCollection.setDeck(player, payload.deck())) {
            CardCollection.syncDeck(player);
            player.displayClientMessage(Component.translatable("message.mineclash.card.deck_rejected"), true);
        }
    }
}
