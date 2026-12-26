package org.liziyowo.mineclash.entity.mob;

import org.liziyowo.mineclash.entity.ai.SummonTeams;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.entity.building.CrownTower;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

public abstract class TowerTroop extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID towerUUID;
    private float attackRadius = 16.0F;

    protected TowerTroop(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {;
        super.registerGoals();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH,20.0D);
    }

    public CrownTower getTower() {
        if (towerUUID == null || level().isClientSide()) {
            return null;
        }
        Entity entity = ((ServerLevel) level()).getEntity(towerUUID);
        if (entity instanceof CrownTower tower) {
            return tower;
        }
        return null;
    }

    public void setTower(CrownTower tower){
        if (tower != null) {
            towerUUID = tower.getUUID();
        } else {
            towerUUID = null;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (towerUUID != null){
            compound.putUUID("tower",towerUUID);
        }
        compound.putFloat("AttackRadius", attackRadius);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.hasUUID("tower")) {towerUUID = compound.getUUID("tower");}
        if (compound.contains("AttackRadius")){attackRadius = compound.getFloat("AttackRadius");}
    }

    @Override
    public void tick() {
        if (!level().isClientSide()){
            CrownTower current = getTower();
            if (current != null) {
                if (!current.isAlive()) {
                    discard();
                    return;
                }
                // The server increments tickCount before dispatching the first tick.
                if (tickCount <= 10) SummonTeams.restoreTower(current, this);
                this.setTarget(current.getTarget());
                setPos(current.getX(), current.getY(1.0), current.getZ());
                setDeltaMovement(Vec3.ZERO);
            } else if (towerUUID != null) {
                // A saved tower can arrive after the troop. Do not spawn a duplicate.
                if (tickCount >= 10) discard();
                return;
            } else if (tickCount < 10) {
                    CrownTower crownTower = new CrownTower(CREntities.CROWN_TOWER.get(), level());
                    crownTower.setPos(this.getX(), this.getY(), this.getZ());
                    crownTower.setYRot(this.getYRot());
                    crownTower.getAttribute(Attributes.MAX_HEALTH).setBaseValue(getTowerHealth());
                    crownTower.setAttackRadius(attackRadius);
                    if (!level().addFreshEntity(crownTower)) return;
                    SummonTeams.link(this, crownTower);
                    setTower(crownTower);
                    setPos(getTower().getX(), getTower().getY(1.0), getTower().getZ());
            }else discard();
        }
        super.tick();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return getTower() == null ? super.hurt(source, amount) : this.getTower().hurt(source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        CrownTower tower = getTower();
        return super.is(entity) || tower != null && tower.is(entity);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    protected double getTowerHealth(){
        return 125.0D;
    }
}
