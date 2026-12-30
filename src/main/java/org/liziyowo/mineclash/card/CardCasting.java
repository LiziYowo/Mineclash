package org.liziyowo.mineclash.card;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.api.CardLevelApi;
import org.liziyowo.mineclash.api.LevelMode;
import org.liziyowo.mineclash.unit.ClashUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 释放一张卡牌：按玩家视线找到落点，按卡牌定义在落点周围生成全部单位，并以 CARD 模式绑定玩家。
 *
 * <p>所有判断都在服务端完成。卡牌必须属于玩家当前的出战牌组且已解锁。
 * 部署位置以落点为原点，按施放者朝向旋转；落点保留坐标小数。地形挡住某个位置时
 * 仅将受阻成员挪向中心，允许单位共享位置。费用在全队加入成功后才结算。部署组可以通过 {@code leader_group} 关联同一张卡里的
 * 队长单位，随从会继承队长的队伍、控制者和可选的归属关系。成功生成后播放卡牌部署音效，
 * 为每个生物登记通用的部署状态；实现 {@link CardSummonAware} 的生物使用自己的登场逻辑，
 * 其余生物使用卡牌数据中的通用 {@code summon_effect}。如果卡牌位于觉醒栏/万能栏，
 * 且已经完成觉醒循环，则使用觉醒形态并在成功出牌后清空该卡循环；卡牌冷却始终生效。</p>
 */
public final class CardCasting {
    private CardCasting() {
    }

    public static boolean cast(ServerPlayer player, ResourceLocation cardId) {
        if (!player.isAlive() || player.isSpectator()) return false;

        CardDefinition definition = CardDefinitions.cardOrNull(cardId);
        if (definition == null) {
            fail(player, "invalid");
            return false;
        }
        List<ResourceLocation> deck = CardCollection.deck(player);
        if (!deck.contains(cardId)) {
            fail(player, "not_in_deck");
            return false;
        }
        if (!CardCollection.isUnlocked(player, cardId)) {
            fail(player, "locked");
            return false;
        }
        long now = player.server.getTickCount();
        long remaining = CardCooldowns.remaining(player, cardId, now);
        if (remaining > 0) {
            fail(player, "cooldown", String.format(Locale.ROOT, "%.1f", remaining / 20.0D));
            return false;
        }
        int slot=deck.indexOf(cardId);
        var play=CardPlay.resolve(player,cardId,slot,CardCollection.evolutionCycles(player,cardId),LAST.get(player));
        if (play==null || !CardCollection.isUnlocked(player,play.face())) {
            fail(player,"invalid");
            return false;
        }
        if (!CardCollection.hasElixir(player,play.cost())) {
            fail(player,"not_enough_elixir",play.cost());
            return false;
        }

        // A linked spell uses its own collision, effect and skill code. Its provider
        // debits the shared profile on success. Never spend that elixir a second time.
        var linked=org.liziyowo.mineclash.api.HandPartner.card(play.face());
        if (linked!=null) {
            var action=org.liziyowo.mineclash.api.HandPartner.card(cardId);
            if (action==null || !action.cast(player,play)) return false;
            if (player.isCreative()) CardCollection.spendElixir(player,play.cost());
            success(player,play,slot,now);
            return true;
        }
        definition=play.shown();
        ServerLevel world=player.serverLevel();
        Vec3 target=CardPlacement.aim(player,1);
        if (!world.hasChunkAt(BlockPos.containing(target)) || !player.mayInteract(world,BlockPos.containing(target))) {
            fail(player,"no_target");
            return false;
        }
        boolean useEvolution=play.evolved();
        List<CardDeploymentGroup> groups=play.groups();

        for (CardDeploymentGroup group : groups) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(group.unit())) {
                fail(player, "invalid");
                return false;
            }
        }

        List<LivingEntity> planned = new ArrayList<>();
        List<List<LivingEntity>> plannedByGroup = new ArrayList<>(groups.size());
        int expected = 0;
        for (CardDeploymentGroup group : groups) {
            List<LivingEntity> groupUnits = new ArrayList<>(group.count());
            plannedByGroup.add(groupUnits);
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(group.unit()).orElse(null);
            if (type == null) {
                discard(planned);
                fail(player, "invalid");
                return false;
            }
            for (LocalOffset localOffset : group.localPositions()) {
                expected++;
                Entity created = type.create(world);
                if (!(created instanceof LivingEntity living)) {
                    if (created != null) created.discard();
                    discard(planned);
                    fail(player, "invalid");
                    return false;
                }
                CardPlacement.place(living,target,player.getYRot(),localOffset);
                if (!world.hasChunkAt(living.blockPosition()) || !player.mayInteract(world,living.blockPosition())) {
                    living.discard();
                    discard(planned);
                    fail(player,"no_target");
                    return false;
                }
                planned.add(living);
                groupUnits.add(living);
            }
        }
        if (planned.isEmpty()) {
            fail(player, "no_space");
            return false;
        }
        if (planned.size() != expected) {
            discard(planned);
            fail(player, "no_space");
            return false;
        }

        int cardLevel = CardCollection.level(player,play.face())+(play.mirror()?1:0);
        for (LivingEntity living : planned) {
            if (living instanceof Mob mob) {
                mob.finalizeSpawn(world, world.getCurrentDifficultyAt(living.blockPosition()),
                        MobSpawnType.MOB_SUMMONED, null);
                if (mob.isSpawnCancelled()) {
                    discard(planned);
                    fail(player, "invalid");
                    return false;
                }
                mob.setPersistenceRequired();
            }
            CardLevelApi.bind(living, cardLevel, LevelMode.CARD, player.getUUID());
            if (useEvolution) {
                ClashUnit unit = ClashUnit.of(living);
                if (unit != null) unit.setEvolved(true);
            }
        }

        long deployStart = world.getGameTime();
        for (LivingEntity living : planned) {
            CardDeployment.start(living, definition.deployTicks(), deployStart);
        }

        int spawned = 0;
        for (LivingEntity living : planned) {
            if (world.addFreshEntity(living)) {
                CardDeployment.sync(living);
                spawned++;
            } else {
                living.discard();
            }
        }
        if (spawned != planned.size()) {
            discard(planned);
            fail(player, "invalid");
            return false;
        }
        linkGroupLeaders(groups, plannedByGroup);
        playDeploySound(world, target, definition);
        for (int index = 0; index < groups.size(); index++) {
            CardDeploymentGroup group = groups.get(index);
            CardSummonEffect effect = group.summonEffect().orElse(null);
            for (LivingEntity unit : plannedByGroup.get(index)) {
                if (unit instanceof CardSummonAware aware) {
                    aware.onCardSummoned(player, definition, group);
                } else if (effect != null) {
                    CardSummonEffects.apply(world, unit, effect);
                }
            }
        }

        CardCollection.spendElixir(player,play.cost());
        success(player,play,slot,now);
        return true;
    }

    private static final java.util.Map<ServerPlayer,ResourceLocation> LAST=new java.util.WeakHashMap<>();
    public static java.util.Optional<ResourceLocation> previous(ServerPlayer player) {
        return java.util.Optional.ofNullable(LAST.get(player));
    }
    static void clear(ServerPlayer p) { LAST.remove(p); }
    private static void success(ServerPlayer player,CardPlay play,int slot,long now){
        if(!play.mirror() && !play.skill()) LAST.put(player,play.face());
        if (!play.skill()) CardCollection.recordEvolutionPlay(player,play.requested(),play.charged(),play.eligible(player,slot));
        CardCooldowns.start(player,play.requested(),play.action().cooldownTicks(),now);
        CardCooldowns.sync(player);
    }

    private static void discard(List<LivingEntity> entities) {
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }

    /**
     * 卡牌全部生成后才建立队长关系，确保队长的 UUID 已经能通过 {@code Level#getEntity} 查到，
     * 这样 SkeletonServant 之类的单位可以立即解析自己的归属。
     */
    private static void linkGroupLeaders(List<CardDeploymentGroup> groups,
                                         List<List<LivingEntity>> unitsByGroup) {
        for (int index = 0; index < groups.size(); index++) {
            int leaderIndex = groups.get(index).leaderGroup();
            if (leaderIndex < 0) continue;
            List<LivingEntity> leaderUnits = unitsByGroup.get(leaderIndex);
            List<LivingEntity> followers = unitsByGroup.get(index);
            if (leaderUnits.isEmpty() || followers.isEmpty()) continue;
            LivingEntity leader = leaderUnits.get(0);
            for (LivingEntity follower : followers) {
                if (follower == leader) continue;
                if (follower instanceof CardLeaderAware aware) aware.bindCardLeader(leader);
                CardLevelApi.inherit(leader, follower);
            }
        }
    }

    private static void playDeploySound(ServerLevel world, Vec3 target, CardDefinition definition) {
        ResourceLocation soundId = definition.deploySound().orElse(CardDefinition.DEFAULT_DEPLOY_SOUND);
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(soundId).orElse(null);
        if (sound == null) return;
        world.playSound(null, target.x, target.y, target.z,
                sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void fail(ServerPlayer player, String reason, Object... args) {
        player.displayClientMessage(Component.translatable("message.mineclash.card." + reason, args), true);
    }
}
