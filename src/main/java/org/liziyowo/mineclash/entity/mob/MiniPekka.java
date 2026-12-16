package org.liziyowo.mineclash.entity.mob;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CRSoundEvents;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.animation.AnimationState;

import java.util.EnumSet;

public class MiniPekka extends ClashMeleeMob {
    private static final EntityDataAccessor<Boolean> CASTING_SKILL = SynchedEntityData.defineId(MiniPekka.class, EntityDataSerializers.BOOLEAN);

    private int pancakeProgress = 0;

    public MiniPekka(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 57.0D)
                .add(Attributes.ATTACK_DAMAGE, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D);
    }

    @Override
    public Rarity getRarity() {
        return Rarity.RARE;
    }

    @Override
    public boolean enableHeroic() {
        return true;
    }

    @Override
    protected DamageSource getSource() {
        return CRDamageSources.heavyAttack(this);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PancakeGoal(this));
        super.registerGoals();
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            if (entityData.get(CASTING_SKILL)) {
                for (int i = 0; i < 12; i++) {
                    double angle = 2 * Math.PI * i / 12;
                    double x = getX() + 0.8f * Math.cos(angle);
                    double z = getZ() + 0.8f * Math.sin(angle);
                    double y = getY() - 0.2f;
                    level().addParticle(ParticleTypes.INSTANT_EFFECT, x, y, z, 0, 0.2, 0);
                }

            }
        }
        super.tick();
    }

    @Override
    protected void onSuccessfulAttack() {
        if (this.heroic() && this.pancakeProgress < 500) {
            this.pancakeProgress += 100;
        }
        super.onSuccessfulAttack();
    }

    @Override
    protected int getPreAttackTicks() {
        return 10;
    }

    @Override
    protected int getPostAttackTicks() {
        return 11;
    }

    @Override
    protected double getAttackRange() {
        return 0.8D;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CASTING_SKILL,false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("PancakeProgress",this.pancakeProgress);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.pancakeProgress = compound.getInt("PancakeProgress");
    }

    @Override
    public boolean canDisableShield() {
        return true;
    }

    @Override
    protected SoundEvent getAttackSound() {
        return CRSoundEvents.MINI_PEKKA_ATTACK.get();
    }

    @Override
    protected SoundEvent getHitSound() {
        return CRSoundEvents.MINI_PEKKA_HIT.get();
    }

    @Override
    protected SoundEvent getStepSound() {
        return CRSoundEvents.MINI_PEKKA_STEP.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return CRSoundEvents.PEKKA_DEATH.get();
    }

    protected  <T extends GeoAnimatable> PlayState attackController(AnimationState<T> state) {
        super.attackController(state);
        state.getController().triggerableAnim("skill",RawAnimation.begin().thenPlay("skill"));
        return PlayState.STOP;
    }

    static class PancakeGoal extends Goal {

        MiniPekka pekka;
        int castingTicks = 0;

        public PancakeGoal(MiniPekka pekka) {
            this.pekka = pekka;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            int willing = 5;
            if (pekka.meleeGoal.isAttacking()){
                willing = 0;
            }
            if (pekka.pancakeProgress >= 500){
                willing *= 5;
            } else if (pekka.pancakeProgress >= 300) {
                willing *= 3;
            } else if (pekka.pancakeProgress >= 200) {
                willing *= 2;
            } else if (pekka.pancakeProgress < 100) {
                willing = 0;
            }
            if (pekka.getHealth() / pekka.getMaxHealth() < 0.5f){
                willing *= 4;
            }else if (pekka.getHealth() / pekka.getMaxHealth() < 0.8f){
                willing *= 2;
            }
            if (pekka.getTeam() != null){
                if(pekka.getTeam().getPlayers().size() > 1){
                    willing *= 2;
                }
            }
            if (pekka.getTarget() != null){
                willing *= 2;
            }
            return willing >= 100 && pekka.canUseHeroSkill();
        }

        @Override
        public boolean canContinueToUse() {
            return castingTicks<20;
        }

        @Override
        public void start() {
            pekka.entityData.set(CASTING_SKILL,true);
            super.start();
        }

        @Override
        public void stop() {
            pekka.entityData.set(CASTING_SKILL,false);
            super.stop();
        }

        @Override
        public void tick() {
            if (castingTicks == 0){
                pekka.useHeroSkill();
                pekka.triggerAnim("attack","skill");
                pekka.playSound(CRSoundEvents.HERO_MINI_PEKKA_SKILL.get());
            }
            if (castingTicks == 18){
                int level = Math.min(pekka.pancakeProgress / 100,5);
                if (level > 0) {
                    pekka.setLevel(pekka.getLevel()+level);
                    pekka.setBoosted(true);
                }
                pekka.heal(pekka.getMaxHealth() * 0.3f);
                pekka.playSound(CRSoundEvents.HERO_MINI_PEKKA_BOOST.get(),1.0f,1.0f);
            }
            if (castingTicks < 20){
                castingTicks++;
            }else {
                this.stop();
            }
            super.tick();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
