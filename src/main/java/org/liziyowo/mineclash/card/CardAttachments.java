package org.liziyowo.mineclash.card;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.liziyowo.mineclash.MineClash;

/** 玩家卡牌数据附件。 */
public final class CardAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MineClash.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CardProfile>> CARD_PROFILE =
            ATTACHMENT_TYPES.register("card_profile", () -> AttachmentType.builder(CardProfile::new)
                    .serialize(CardProfile.CODEC)
                    .copyOnDeath()
                    .build());

    /** 任意生物通用的卡牌部署计时；网络同步后客户端据世界时间渲染下落动画。 */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CardDeploymentState>> CARD_DEPLOYMENT =
            ATTACHMENT_TYPES.register("card_deployment", () -> AttachmentType.builder(() -> CardDeploymentState.NONE)
                    .serialize(CardDeploymentState.CODEC)
                    .sync(CardDeploymentState.STREAM_CODEC)
                    .build());

    private CardAttachments() {
    }
}
