package org.liziyowo.mineclash;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import org.liziyowo.mineclash.effect.CREffects;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.List;
import java.util.stream.Collectors;

public class CRUtils {
    public static List<LivingEntity> sortEntitiesByHealth(List<LivingEntity> entities) {
        return entities.stream()
                .sorted((entity1, entity2) -> {
                    double health1 = entity1.getHealth();
                    double health2 = entity2.getHealth();
                    return Double.compare(health1, health2);
                })
                .collect(Collectors.toList());
    }
    public static List<LivingEntity> sortEntitiesByDistance(List<LivingEntity> entities, LivingEntity centerEntity) {
        return entities.stream()
                .sorted((entity1, entity2) -> {
                    double distance1 = entity1.distanceToSqr(centerEntity);
                    double distance2 = entity2.distanceToSqr(centerEntity);
                    return Double.compare(distance1, distance2);
                })
                .collect(Collectors.toList());
    }
    public static void applyAttributeModifier(LivingEntity livingEntity, Holder<Attribute> attributes, AttributeModifier attributeModifier){
        if (livingEntity.getAttribute(attributes).getModifier(attributeModifier.id()) == null) {
            livingEntity.getAttribute(attributes).addPermanentModifier(attributeModifier);
        }
    }
    public static void removeAttributeModifier(LivingEntity livingEntity, Holder<Attribute> attributes, AttributeModifier attributeModifier){
        if (livingEntity.getAttribute(attributes).getModifier(attributeModifier.id()) != null) {
            livingEntity.getAttribute(attributes).removeModifier(attributeModifier);
        }
    }

    public static List<LivingEntity> getNearbyEntities(Entity centerEntity, boolean isSameTeam, double range) {
        return getNearbyEntities(centerEntity,isSameTeam,range,range,range);
    }

    public static List<LivingEntity> getNearbyEntities(Entity centerEntity, boolean isSameTeam, double xRange, double yRange, double zRange) {
        Level world = centerEntity.level();
        AABB boundingBox = centerEntity.getBoundingBox().inflate(xRange, yRange, zRange);

        return world.getEntitiesOfClass(LivingEntity.class, boundingBox)
                .stream()
                .filter(entity -> entity != centerEntity)
                .filter(entity -> entity.canBeSeenAsEnemy())
                .filter(entity -> isSameTeam == isInSameTeam(centerEntity, entity))
                .filter(entity -> !isPlayerInCreativeOrSpectator(entity))
                .collect(Collectors.toList());
    }

    /**
     * 判断实体是否为创造或旁观者玩家。
     */
    public static boolean isPlayerInCreativeOrSpectator(Entity entity) {
        return entity instanceof Player player &&
                (player.isCreative() || player.isSpectator());
    }

    public static boolean isInSameTeam(Entity entity1, Entity entity2) {
        return entity1.getTeam() != null && entity1.getTeam().isAlliedTo(entity2.getTeam());
    }

    public static boolean isMoving(PathfinderMob entity){
        return entity.getNavigation().isInProgress() || entity.getDeltaMovement().lengthSqr() >= 0.01;
    }

    public static void addFireTicks(Entity entity,int time){
        entity.setRemainingFireTicks(entity.getRemainingFireTicks() + time);
    }
    public static float getHealthPercent(LivingEntity entity){
        return entity.getHealth() / entity.getMaxHealth();
    }

    public static void addEntityToTeam(Entity entity,String team) {
        Scoreboard score= entity.level().getScoreboard();
        PlayerTeam scoreTeam = score.getPlayerTeam(team);
        if (scoreTeam == null) {
            scoreTeam = score.addPlayerTeam(team);
        }
        score.addPlayerToTeam(entity.getStringUUID(), scoreTeam);
    }

    public static void addEntityToTeam(Entity entity, Team team){
        addEntityToTeam(entity,team.getName());
    }

    public static void addEntityToTeam(Entity entity1, Entity team){
        if (team.getTeam() != null){
            addEntityToTeam(entity1,team.getTeam());
        }
    }

    public static void addEntitiesToTeam(List<Entity> entities, Entity team){
        for (Entity entity : entities) {
            addEntityToTeam(entity,team);
        }
    }

    public static void breakBlocksInBoundingBox(Entity entity) {
        if (entity.level().isClientSide) return;

        if (!entity.level().getGameRules()
                .getBoolean(GameRules.RULE_MOBGRIEFING))
            return;

        AABB box = entity.getBoundingBox();

        int minX = Mth.floor(box.minX);
        int minY = Mth.floor(box.minY);
        int minZ = Mth.floor(box.minZ);
        int maxX = Mth.floor(box.maxX);
        int maxY = Mth.floor(box.maxY);
        int maxZ = Mth.floor(box.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = entity.level().getBlockState(pos);

                    if (!state.isAir() && state.getDestroySpeed(entity.level(), pos) >= 0 && !state.is(BlockTags.WITHER_IMMUNE)) {
                        entity.level().destroyBlock(pos, true, entity);
                    }
                }
            }
        }
    }

    public static boolean isInRange(Entity center,LivingEntity entity , double range) {
        AABB attackBox = center.getBoundingBox().inflate(range);
        return attackBox.intersects(entity.getHitbox());
    }

    public static boolean isFrozen(LivingEntity entity) {
        return entity != null && entity.hasEffect(CREffects.FREEZE);
    }

    public static boolean isStunned(LivingEntity entity) {
        return entity != null && entity.hasEffect(CREffects.STUN);
    }

    /**
     * 生物是否正处在热源中 —— 身上着火、浸在熔岩里，或碰撞盒接触到火方块。
     * 冰冻会被热源融化，所以对火免疫（护盾 / 烈焰人之类）的生物站在火里同样算数。
     */
    public static boolean isNearHeat(LivingEntity entity) {
        if (entity.isOnFire() || entity.isInLava()) {
            return true;
        }
        return entity.level()
                .getBlockStatesIfLoaded(entity.getBoundingBox().deflate(1.0E-6))
                .anyMatch(state -> state.is(BlockTags.FIRE));
    }

    /** 冻结被热源融化：移出冰冻效果（沿用同样的服务端约束）。 */
    public static void meltFreeze(LivingEntity entity) {
        if (entity.level().isClientSide) {
            return;
        }
        entity.removeEffect(CREffects.FREEZE);
    }

    public static void interruptActions(LivingEntity entity) {
        if (entity.level().isClientSide || !(entity instanceof Mob mob)) {
            return;
        }
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setAggressive(false);
        mob.setJumping(false);
        mob.getNavigation().stop();
        stopRunningGoals(mob.goalSelector);
        stopRunningGoals(mob.targetSelector);
    }

    public static void stopTriggeredAnimations(LivingEntity entity) {
        if (!(entity instanceof GeoEntity geo)) {
            return;
        }
        AnimatableInstanceCache cache = geo.getAnimatableInstanceCache();
        if (cache == null) {
            return;
        }
        AnimatableManager<?> manager = cache.getManagerForId(entity.getId());
        if (manager == null) {
            return;
        }
        for (String controllerName : manager.getAnimationControllers().keySet()) {
            manager.stopTriggeredAnimation(controllerName, null);
        }
    }

    public static void stopRunningGoals(GoalSelector selector) {
        for (WrappedGoal wrappedGoal : selector.getAvailableGoals()) {
            if (wrappedGoal.isRunning()) {
                wrappedGoal.stop();
            }
        }
    }
}


