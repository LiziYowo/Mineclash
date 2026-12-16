package org.liziyowo.mineclash.entity;

import org.liziyowo.mineclash.util.SplashUtils;
import org.liziyowo.mineclash.CRDamageSources;
import org.liziyowo.mineclash.CREntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class Tornado extends Entity {
    public Mob owner;
    private int lifeTicks = 10;
    private float radius = 5.0f;

    public Tornado(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    public Tornado(Mob owner) {
        super(CREntities.TORNADO.get(), owner.level());
        this.owner = owner;
        this.moveTo(owner.position());
    }

    @Override
    public void tick() {
        super.tick();
        List<LivingEntity> entities = SplashUtils.findEnemiesInCylinder(owner != null ? owner : this,
                this.getBoundingBox().getCenter(), radius, radius);
        if (level().isClientSide){
            for (int i = 0; i < 12; i++) {
                double angle =
                        Math.toRadians((tickCount * 36 + i * 30));

                double x = getX() + Math.cos(angle) * radius;
                double z = getZ() + Math.sin(angle) * radius;
                double y = getY() + i * 0.2;

                double xSpeed = (getX()-x) * 0.1;
                double zSpeed = (getZ()-z) * 0.1;

                level().addParticle(
                        ParticleTypes.CLOUD,
                        x, y, z,
                        xSpeed, 0.05, zSpeed
                );
            }
            for (int i = 0; i < 30; i++) {
                double x = getX() + (random.nextDouble() - 0.5) * radius * 2;
                double y = getY() + (random.nextDouble() - 0.5) * radius ;
                double z = getZ() + (random.nextDouble() - 0.5) * radius * 2;

                double xSpeed = (getX()-x) * 0.05;
                double zSpeed = (getZ()-z) * 0.05;

                level().addParticle(ParticleTypes.CRIT, x,y,z,xSpeed,0.05,zSpeed);
                if (x*x + z*z < radius*radius){

                }
            }
        }else {
            for(LivingEntity entity : entities){
                Vec3 vec = position().subtract(entity.position());
                double distance = vec.length();
                if (distance < 0.3)
                    continue;
                double strength = 0.05 * (2.0 - distance / radius);

                vec = vec.normalize().scale(strength);
                Vec3 tan = new Vec3(-vec.z(), 0, vec.x()).scale(0.5d);

                entity.setDeltaMovement(
                        entity.getDeltaMovement()
                                .add(vec)
                                .add(tan)
                );
                entity.setDeltaMovement(
                        entity.getDeltaMovement().add(0, 0.03, 0)
                );
            }
            if (--lifeTicks < 0) {
                for(LivingEntity entity : entities){
                    entity.hurt(CRDamageSources.tornado(this, owner), 3.5f);
                }
                this.discard();
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {

    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {

    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {

    }
}
