package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.util.SplashUtils;
import org.liziyowo.mineclash.util.TargetUtils;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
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

    public Valkyrie(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH,76.0D)
                .add(Attributes.MOVEMENT_SPEED,0.2D)
                .add(Attributes.ATTACK_DAMAGE,10.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE,0.75D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.RARE;
    }

    @Override
    public boolean evolvable() {
        return true;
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
            super(mob, 1.2D, 2, 14, 14, 1.2D);
        }

        @Override
        protected void handleIdle(LivingEntity target) {
            if (cooldownTicks > 0) cooldownTicks--;
            // 接近敌群时才计算中心。空集合退回当前目标，防止坐标变成 NaN。
            if (mob.tickCount % 5 == 0 || mob.getNavigation().isDone() && mob.tickCount % 3 == 0) {
                AABB box = target.getBoundingBox().inflate(attackRange * 2, 0, attackRange * 2);
                var group = mob.level().getEntitiesOfClass(LivingEntity.class, box, TargetUtils.enemyFilter(mob));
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
            return !SplashUtils.findEnemiesInCylinder(this.mob, this.mob.getBoundingBox().getCenter(),
                    this.attackRange, this.attackRange).isEmpty();
        }

        @Override
        public void onAttackStart() {
            mob.triggerAnim("attack","attack");
        }

        @Override
        protected void performAttack(LivingEntity target) {
            List<LivingEntity> targets = SplashUtils.findEnemiesInCylinder(this.mob,
                    this.mob.getBoundingBox().getCenter(), this.attackRange, this.attackRange);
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
    }
}
