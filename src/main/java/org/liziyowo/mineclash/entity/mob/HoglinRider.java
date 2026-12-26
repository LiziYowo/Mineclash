package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.entity.ai.SummonTeams;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.entity.building.Building;
import org.liziyowo.mineclash.entity.ai.GenericAttackGoal;

public class HoglinRider extends Monster {

    /* https://clashroyale.fandom.com/wiki/Hog_Rider */

    private GenericAttackGoal<HoglinRider> meleeAttackGoal;
    public HoglinRider(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes(){
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH,24.0D)
                .add(Attributes.FOLLOW_RANGE,32.0D)
                .add(Attributes.ATTACK_DAMAGE,5.0D)
                .add(Attributes.MOVEMENT_SPEED,0.20D);
    }

    @Override
    protected void registerGoals() {
        meleeAttackGoal = new GenericAttackGoal<>(this,0.8D,3,6,7,1.0D);
        goalSelector.addGoal(0, meleeAttackGoal);
        targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(this, Building.class,true));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        super.registerGoals();
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        Hoglin hoglin = EntityType.HOGLIN.create(this.level());
        if (hoglin != null){
            hoglin.moveTo(this.getEyePosition());
            hoglin.finalizeSpawn(level,difficulty,spawnType,spawnGroupData);
            if (level.addFreshEntity(hoglin)) {
                SummonTeams.link(this, hoglin);
                this.startRiding(hoglin);
            }
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }
}
