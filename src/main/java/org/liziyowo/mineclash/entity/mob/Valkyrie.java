package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.util.SplashUtils;
import org.liziyowo.mineclash.util.TargetUtils;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.entity.Tornado;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;

import java.util.List;

public class Valkyrie extends ClashMob {

/*
    https://clashroyale.fandom.com/wiki/Valkyrie
    https://clashroyale.fandom.com/wiki/Valkyrie/Evolution
*/

    /**
     * 旋转斧的攻击判定竖直半高相对碰撞箱高度的比例。
     * 斧刃实际扫过的是躯干附近的扁平区域，不应按全身高度取 0.75。
     */
    private static final double ATTACK_VERTICAL_HALF_HEIGHT_FACTOR = 0.25D;

    public Valkyrie(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0,new ValkyrieAttackGoal(this));
        super.registerGoals();
    }

    @Override
    public boolean canDisableShield() {
        return true;
    }

    @Override
    protected SoundEvent getAttackSound() {
        return this.evolved() ? CRSoundEvents.EVOLVED_VALKYRIE_ATTACK.get() : CRSoundEvents.VALKYRIE_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return CRSoundEvents.VALKYRIE_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.VALKYRIE_STEP.get();
    }

    private static class ValkyrieAttackGoal extends GenericAttackGoal<Valkyrie> {

        public ValkyrieAttackGoal(Valkyrie mob) {
            super(mob, mob::interactionRange,
                    () -> mob.getBbHeight() * ATTACK_VERTICAL_HALF_HEIGHT_FACTOR,
                    2, 14, 14, 1.2D);
        }

        @Override
        protected void handleIdle(LivingEntity target) {
            if (cooldownTicks > 0) cooldownTicks--;
            // 接近敌群时才计算中心。空集合退回当前目标，防止坐标变成 NaN。
            if (mob.tickCount % 5 == 0 || mob.getNavigation().isDone() && mob.tickCount % 3 == 0) {
                AABB box = target.getBoundingBox().inflate(attackRange * 2, 0, attackRange * 2);
                var group = mob.level().getEntitiesOfClass(LivingEntity.class, box,
                        TargetUtils.enemyFilter(mob).and(mob::canTargetByState));
                Vec3 center = Vec3.ZERO;
                for (LivingEntity enemy : group) center = center.add(enemy.position());
                center = group.isEmpty() ? target.position() : center.scale(1.0 / group.size());
                mob.getNavigation().moveTo(center.x, center.y, center.z, moveSpeedModifier);
            }
            if (!isCooldown()){
                if (canPerformAttack(target)) {
                    attackState = AttackState.PRE_ATTACK;
                    currentTarget = target;
                    stateTicks = 0;
                }
            }
        }

        @Override
        protected boolean canPerformAttack(LivingEntity entity) {
            return !findAttackTargets().isEmpty();
        }

        @Override
        public void onAttackStart() {
            mob.triggerAnim("attack","attack");
        }

        @Override
        protected void performAttack(LivingEntity target) {
            List<LivingEntity> targets = findAttackTargets();
            for (LivingEntity entity : targets) {
                entity.hurt(mob.damageSources().mobAttack(mob), (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
            if (mob.evolved()){
                Level level = mob.level();
                Tornado tornado = CREntities.TORNADO.get().create(level);
                tornado.owner = mob;
                tornado.setPos(mob.position());
                level.addFreshEntity(tornado);
            }
            mob.playAttackSound();
        }

        private List<LivingEntity> findAttackTargets() {
            return SplashUtils.findEnemiesInCylinder(this.mob,
                    this.mob.getBoundingBox().getCenter(),
                    this.attackRange + this.mob.getBbWidth() * 0.5D,
                    this.mob.getBbHeight() * ATTACK_VERTICAL_HALF_HEIGHT_FACTOR,
                    this.mob.getBbHeight() * ATTACK_VERTICAL_HALF_HEIGHT_FACTOR);
        }
    }
}
