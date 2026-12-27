package org.liziyowo.mineclash.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;

public abstract class ClashMeleeMob extends ClashMob {

    protected GenericAttackGoal meleeGoal;

    protected ClashMeleeMob(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerCustomGoals() {
        meleeGoal = new GenericAttackGoal<>(this, this::getAttackRange,
                () -> this.getBbHeight() * 0.75D,
                getPreAttackTicks(), getPostAttackTicks(), getPostAttackTicks(), getSpeedModifier()){
            @Override
            public void tick() {
                super.tick();
                this.attackRange = mob.getAttackRange();
                this.moveSpeedModifier = mob.getSpeedModifier();
            }

            @Override
            public void onAttackStart() {
                mob.triggerPreAnim();
            }

            @Override
            protected void performAttack(LivingEntity target) {
                if (mob.doHurtTarget(target)){
                    onSuccessfulAttack();
                }
                super.performAttack(target);
            }
        };
        goalSelector.addGoal(1,meleeGoal);
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        float f = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE) * this.getDamageMultiplier();
        DamageSource damagesource = this.getSource();
        if (this.level() instanceof ServerLevel serverlevel) {
            f = EnchantmentHelper.modifyDamage(serverlevel, this.getWeaponItem(), entity, damagesource, f);
        }

        boolean flag = entity.hurt(damagesource, f);
        if (flag) {
            float f1 = this.getKnockback(entity, damagesource);
            if (f1 > 0.0F && entity instanceof LivingEntity livingentity) {
                livingentity.knockback(
                        (double)(f1 * 0.5F),
                        (double) Mth.sin(this.getYRot() * (float) (Math.PI / 180.0)),
                        (double)(-Mth.cos(this.getYRot() * (float) (Math.PI / 180.0)))
                );
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            }

            if (this.level() instanceof ServerLevel serverlevel1) {
                EnchantmentHelper.doPostAttackEffects(serverlevel1, entity, damagesource);
            }

            this.setLastHurtMob(entity);
            this.playAttackSound();
        }

        return flag;
    }

    protected void onSuccessfulAttack(){}

    protected void triggerPreAnim(){
        this.triggerAnim("attack","attack");
    }

    protected abstract int getPreAttackTicks();

    protected abstract int getPostAttackTicks();

    protected double getAttackRange(){
        return interactionRange();
    }

    protected float getDamageMultiplier(){return 1.0f;}

    protected double getSpeedModifier(){return 1.2D;}

    protected DamageSource getSource(){return damageSources().mobAttack(this);}


}
