package org.liziyowo.mineclash.card;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.liziyowo.mineclash.MineClash;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 卡牌释放音效与部署结束音效的播放入口。
 *
 * <p>尾音不能使用 {@code MinecraftServer#tell} 的 {@code TickTask} 延迟，
 * 因为该任务队列在服务器空闲时会提前执行。这里按关卡游戏时间记录到期 tick，
 * 在 {@link LevelTickEvent.Post} 中严格等到部署时间结束后再播放。</p>
 */
@EventBusSubscriber(modid = MineClash.MODID)
public final class CardDeploySoundScheduler {
    private static final Map<ServerLevel, List<Pending>> PENDING = new WeakHashMap<>();

    private CardDeploySoundScheduler() {
    }

    public static void playNow(ServerLevel level, BlockPos target, ResourceLocation soundId) {
        playNow(level, Vec3.atCenterOf(target), soundId);
    }

    /** 以实际落点（含小数坐标）播放卡牌释放音效。 */
    public static void playNow(ServerLevel level, Vec3 target, ResourceLocation soundId) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(soundId).orElse(null);
        if (sound == null) return;
        level.playSound(null, target.x, target.y, target.z,
                sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 在延迟 tick 后的关卡 tick 末尾播放；0 tick 立即播放。 */
    public static void schedule(ServerLevel level, BlockPos target, ResourceLocation soundId, int delayTicks) {
        schedule(level, Vec3.atCenterOf(target), soundId, delayTicks);
    }

    /** 在延迟 tick 后的关卡 tick 末尾播放；0 tick 立即播放。 */
    public static void schedule(ServerLevel level, Vec3 target, ResourceLocation soundId, int delayTicks) {
        if (delayTicks <= 0) {
            playNow(level, target, soundId);
            return;
        }
        long dueGameTime = level.getGameTime() + delayTicks;
        PENDING.computeIfAbsent(level, ignored -> new ArrayList<>())
                .add(new Pending(dueGameTime, soundId, target));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        List<Pending> pending = PENDING.get(level);
        if (pending == null || pending.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Pending> iterator = pending.iterator();
        while (iterator.hasNext()) {
            Pending entry = iterator.next();
            if (now < entry.dueGameTime()) continue;
            iterator.remove();
            playNow(level, entry.target(), entry.soundId());
        }
        if (pending.isEmpty()) PENDING.remove(level);
    }

    private record Pending(long dueGameTime, ResourceLocation soundId, Vec3 target) {
    }
}
