package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.util.SplashUtils;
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
            cooldownTicks--;
            AABB box = target.getBoundingBox().inflate(attackRange*2,0,attackRange*2);
            List<LivingEntity> list = mob.level().getEntitiesOfClass(LivingEntity.class,box);
            list.removeIf(entity ->
                    (entity.isAlliedTo(mob) && !mob.canAttack(entity)) ||
                            (entity instanceof Player player && (player.isCreative() || player.isSpectator()))
            );
            double sumX = 0,sumY = 0,sumZ = 0;
            for (LivingEntity entity : list){
                sumX += entity.getX();
                sumY += entity.getY();
                sumZ += entity.getZ();
            }
            int entityAmount = list.size();
            Vec3 pos = new Vec3(sumX/entityAmount,sumY/entityAmount,sumZ/entityAmount);

            Path path = mob.getNavigation().createPath(pos.x, pos.y, pos.z, 0);
            if (path != null && path.canReach()){
                mob.getNavigation().moveTo(path, moveSpeedModifier);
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
