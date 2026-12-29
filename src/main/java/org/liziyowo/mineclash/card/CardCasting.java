package org.liziyowo.mineclash.card;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
 * 部署位置以落点为原点，按施放者朝向旋转；每个位置都会在落点上下有限范围内寻找
 * 可站立的地面并检查碰撞。只要定义中的一个单位无法放下，整张卡牌就失败且不扣圣水，
 * 避免出现只生成一半单位的情况。部署组可以通过 {@code leader_group} 关联同一张卡里的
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
        if (!CardCollection.hasElixir(player, definition.elixirCost())) {
            fail(player, "not_enough_elixir", definition.elixirCost());
            return false;
        }

        ServerLevel world = player.serverLevel();
        BlockPos target = CardPlacement.findTarget(world, player);
        if (target == null) {
            fail(player, "no_target");
            return false;
        }

        int deckSlot = deck.indexOf(cardId);
        CardSlotType slotType = CardDeckRules.slotType(player, deckSlot);
        CardEvolution evolution = definition.evolution().orElse(null);
        boolean evolutionEligible = slotType.evolutionCapable() && evolution != null;
        boolean useEvolution = evolutionEligible
                && CardCollection.evolutionCycles(player, cardId) >= evolution.cycles();
        List<CardDeploymentGroup> groups = useEvolution
                ? evolution.deploy().orElse(definition.deployment())
                : definition.deployment();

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
                if (!placeUnit(world, living, player, target, localOffset)) {
                    living.discard();
                    continue;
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

        int cardLevel = CardCollection.level(player, cardId);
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

        CardCollection.spendElixir(player, definition.elixirCost());
        CardCollection.recordEvolutionPlay(player, cardId, useEvolution, evolutionEligible);
        CardCooldowns.start(player, cardId, definition.cooldownTicks(), now);
        CardCooldowns.sync(player);
        return true;
    }

    /**
     * 把单位放到局部坐标 {@code localOffset} 对应的世界横坐标处，并在落点高度附近找一个
     * 有坚实顶面的地面。落点本身也使用同一套逻辑，所以单单位卡牌同样会在目标正下方
     * 被挡住时尝试附近可站立的位置。
     */
    private static boolean placeUnit(ServerLevel world, LivingEntity living, ServerPlayer player, BlockPos target,
                                     LocalOffset localOffset) {
        Vec3 pos = CardPlacement.horizontal(target, player, localOffset);
        for (int dy : CardPlacement.UNIT_FLOOR_OFFSETS) {
            int feetY = target.getY() + dy;
            BlockPos floorPos = new BlockPos(Mth.floor(pos.x()), feetY - 1, Mth.floor(pos.z()));
            if (!world.isInWorldBounds(floorPos)) continue;
            if (!world.getBlockState(floorPos).isFaceSturdy(world, floorPos, Direction.UP)) continue;
            living.moveTo(pos.x(), feetY, pos.z(), player.getYRot(), 0.0F);
            living.setYHeadRot(player.getYRot());
            if (world.noCollision(living)) {
                return true;
            }
        }
        return false;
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

    private static void playDeploySound(ServerLevel world, BlockPos target, CardDefinition definition) {
        ResourceLocation soundId = definition.deploySound().orElse(CardDefinition.DEFAULT_DEPLOY_SOUND);
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(soundId).orElse(null);
        if (sound == null) return;
        world.playSound(null, target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D,
                sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void fail(ServerPlayer player, String reason, Object... args) {
        player.displayClientMessage(Component.translatable("message.mineclash.card." + reason, args), true);
    }
}
