package org.liziyowo.mineclash.entity.mob;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;

public class TowerPrincess extends TowerTroop implements RangedAttackMob {
    public TowerPrincess(EntityType<? extends TowerPrincess> entityType, Level level) {
        super(entityType, level);
    }


    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0,new RangedAttackGoal(this,1.0,8,32));
        super.registerGoals();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        double spawnx = this.getX();
        double spawny = this.getEyeY();
        double spawnz = this.getZ();
        double dx = target.getX() + target.getDeltaMovement().x - spawnx;
        double dy = target.getY(1.0D) + distanceToSqr(target)/250 + target.getDeltaMovement().y - spawny;
        double dz = target.getZ() + target.getDeltaMovement().z - spawnz;
        Arrow arrow = new Arrow(EntityType.ARROW,level()){
            @Override
            protected void doKnockback(LivingEntity entity, DamageSource damageSource) {

            }
            @Override
            protected boolean canHitEntity(Entity target) {
                return super.canHitEntity(target) && target!=getTower();
            }
        };
        arrow.setBaseDamage(4.5f);
        arrow.setOwner(this);
        arrow.setPos(spawnx,spawny,spawnz);
        arrow.shoot(dx,dy,dz,2.0f,0.0f);
        level().addFreshEntity(arrow);
    }
}
