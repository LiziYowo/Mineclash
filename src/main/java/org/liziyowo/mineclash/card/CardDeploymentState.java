package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * 一次卡牌部署的计时状态，作为实体附件保存在任意 {@link net.minecraft.world.entity.LivingEntity}
 * 上，不依赖具体生物类。
 *
 * <p>只同步开始时间和总时长，客户端按世界时间计算进度；无需每 tick 发送剩余时间。
 * 部署结束后由服务端清理附件。</p>
 */
public record CardDeploymentState(long startGameTime, int totalTicks) {
    public static final CardDeploymentState NONE = new CardDeploymentState(0L, 0);

    public static final Codec<CardDeploymentState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("start_game_time").forGetter(CardDeploymentState::startGameTime),
            Codec.intRange(0, CardDefinition.MAX_DEPLOY_TICKS).fieldOf("total_ticks")
                    .forGetter(CardDeploymentState::totalTicks)
    ).apply(instance, CardDeploymentState::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CardDeploymentState> STREAM_CODEC = StreamCodec.of(
            (buf, state) -> {
                buf.writeLong(state.startGameTime());
                buf.writeVarInt(state.totalTicks());
            },
            buf -> new CardDeploymentState(buf.readLong(), buf.readVarInt())
    );

    public CardDeploymentState {
        if (totalTicks < 0 || totalTicks > CardDefinition.MAX_DEPLOY_TICKS) {
            throw new IllegalArgumentException("Invalid Clash card deployment ticks: " + totalTicks);
        }
    }

    /** 是否仍处于部署阶段。 */
    public boolean activeAt(long gameTime) {
        return totalTicks > 0 && gameTime < startGameTime + totalTicks;
    }

    /** 部署进度 0（开始）到 1（结束），带客户端渲染插值。 */
    public float progressAt(long gameTime, float partialTick) {
        if (totalTicks <= 0) return 1.0F;
        float elapsed = (float) (gameTime - startGameTime) + partialTick;
        return Mth.clamp(elapsed / totalTicks, 0.0F, 1.0F);
    }
}
