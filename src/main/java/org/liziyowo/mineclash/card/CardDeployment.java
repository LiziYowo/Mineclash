package org.liziyowo.mineclash.card;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 任意生物通用的卡牌部署状态入口。
 *
 * <p>数据存在实体的 {@link CardAttachments#CARD_DEPLOYMENT} 附件里，所以原版生物、
 * 其他模组生物和本模组生物使用同一套计时、同步与持久化逻辑。</p>
 */
public final class CardDeployment {
    private CardDeployment() {
    }

    /** 在服务端登记部署状态；实体加入世界后再调用 {@link #sync(LivingEntity)} 同步给客户端。 */
    public static void start(LivingEntity entity, int ticks, long gameTime) {
        if (ticks <= 0) return;
        entity.setData(CardAttachments.CARD_DEPLOYMENT.get(), new CardDeploymentState(gameTime, ticks));
    }

    /** 把当前部署状态同步给正在追踪该实体的客户端。 */
    public static void sync(LivingEntity entity) {
        if (entity.hasData(CardAttachments.CARD_DEPLOYMENT.get())) {
            entity.syncData(CardAttachments.CARD_DEPLOYMENT.get());
        }
    }

    public static boolean isDeploying(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return false;
        CardDeploymentState state = living.getExistingData(CardAttachments.CARD_DEPLOYMENT.get()).orElse(null);
        return state != null && state.activeAt(living.level().getGameTime());
    }

    /** 服务端 tick 清理已到期的部署状态。 */
    public static void expire(LivingEntity entity) {
        CardDeploymentState state = entity.getExistingData(CardAttachments.CARD_DEPLOYMENT.get()).orElse(null);
        if (state == null || state.activeAt(entity.level().getGameTime())) return;
        entity.removeData(CardAttachments.CARD_DEPLOYMENT.get());
        entity.syncData(CardAttachments.CARD_DEPLOYMENT.get());
    }
}
