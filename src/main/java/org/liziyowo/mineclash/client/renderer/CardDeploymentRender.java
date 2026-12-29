package org.liziyowo.mineclash.client.renderer;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.card.CardAttachments;
import org.liziyowo.mineclash.card.CardDeploymentState;

/**
 * 卡牌部署的纯视觉表现：逻辑位置仍在地面，渲染时把模型向上偏移，再在部署时间内落回原位。
 * 不改变碰撞箱、命中或实际位置，因此没有落地伤害或其他玩法效果。
 */
public final class CardDeploymentRender {
    private static final float FALL_HEIGHT_BASE = 4.0F;
    private static final float FALL_HEIGHT_PER_BLOCK = 1.2F;
    private static final float FALL_HEIGHT_CAP = 3.0F;

    private CardDeploymentRender() {
    }

    public static float fallOffset(Entity entity, float partialTick) {
        if (!(entity instanceof LivingEntity living)) return 0.0F;
        CardDeploymentState state = living.getExistingData(CardAttachments.CARD_DEPLOYMENT.get()).orElse(null);
        if (state == null) return 0.0F;
        long gameTime = living.level().getGameTime();
        if (!state.activeAt(gameTime)) return 0.0F;
        float progress = state.progressAt(gameTime, partialTick);
        float height = FALL_HEIGHT_BASE
                + Math.min(FALL_HEIGHT_CAP, living.getBbHeight()) * FALL_HEIGHT_PER_BLOCK;
        return height * (1.0F - progress * progress);
    }
}
