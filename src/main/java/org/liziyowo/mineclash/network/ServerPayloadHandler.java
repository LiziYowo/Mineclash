package org.liziyowo.mineclash.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.unit.ClashUnit;

/**
 * 服务端网络包处理：处理客户端发来的调试编辑请求。
 */
public final class ServerPayloadHandler {

    private ServerPayloadHandler() {
    }

    public static void handleEditClashMob(ServerPlayer player, EditClashMobPayload payload) {
        Entity entity = player.level().getEntity(payload.entityId());
        if (entity instanceof LivingEntity mob) {
            // 等级对所有生物生效；Evolved / Heroic 仍是 ClashUnit 能力
            CRLeveled.set(mob, payload.level());
            ClashUnit clashMob = ClashUnit.of(mob);
            if (clashMob != null) {
                clashMob.setEvolved(payload.evolved());
                clashMob.setHeroic(payload.heroic());
            }
        }
    }
}
