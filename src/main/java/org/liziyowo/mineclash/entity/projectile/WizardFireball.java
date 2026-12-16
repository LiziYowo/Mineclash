package org.liziyowo.mineclash.entity.projectile;

import org.liziyowo.mineclash.util.TargetUtils;
import org.liziyowo.mineclash.CREntities;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.List;

public class WizardFireball extends ThrowableProjectile implements GeoEntity {

    public WizardFireball(EntityType<? extends WizardFireball> entityType, Level level) {
        super(entityType, level);
    }

    public WizardFireball(double x, double y, double z, Level level) {
        super(CREntities.WIZARD_FIREBALL.get(), x, y, z, level);
    }

    public WizardFireball(LivingEntity shooter, Level level) {
        super(CREntities.WIZARD_FIREBALL.get(), shooter, level);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        List<LivingEntity> entities =
        TargetUtils.getNearbyEntities(this,false, 1.5D);
        for (LivingEntity entity : entities){
            entity.hurt(damageSources().indirectMagic(this,getOwner()),8.0f);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {

    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return null;
    }
}
