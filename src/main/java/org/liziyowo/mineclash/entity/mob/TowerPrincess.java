package org.liziyowo.mineclash.entity.mob;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.combat.AimMode;
import org.liziyowo.mineclash.combat.RangedAttackProfile;
import org.liziyowo.mineclash.combat.RangedAttackService;
import org.liziyowo.mineclash.combat.TrajectoryMode;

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
        TowerPrincess self = this;
        RangedAttackProfile profile = RangedAttackProfile.builder(TrajectoryMode.STRAIGHT)
                .launchPoint(RangedAttackProfile.LaunchPoint.eye(0.0D, 0.0D))
                .aim(AimMode.LEAD_ONE_TICK, target.getBbHeight() * 0.6D, 1.0D / 250.0D)
                .speed(2.0D)
                .build();
        RangedAttackService.fireProjectile(level(), this, target, profile,
                (level, shooter, launch) -> {
                    Arrow arrow = new Arrow(EntityType.ARROW, level) {
                        @Override
                        protected void doKnockback(LivingEntity entity, DamageSource damageSource) {
                        }

                        @Override
                        protected boolean canHitEntity(Entity target) {
                            return super.canHitEntity(target) && target != self.getTower();
                        }
                    };
                    arrow.setBaseDamage(4.5f);
                    RangedAttackService.applyShootVelocity(arrow, launch);
                    return arrow;
                });
    }
}
