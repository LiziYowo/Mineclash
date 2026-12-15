package org.liziyowo.mineclash.entity.projectile;

import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.item.CRItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Objects;

public class MusketBullet extends ThrowableItemProjectile {
    private float baseDamage;
    private boolean deflected = false;

    public MusketBullet(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public MusketBullet(double x, double y, double z, Level level) {
        super(CREntities.MUSKET_BULLET.get(), x, y, z, level);
    }

    public MusketBullet(LivingEntity shooter, Level level) {
        super(CREntities.MUSKET_BULLET.get(), shooter, level);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        boolean canHit = true;
        Entity entity = result.getEntity();
        Entity owner = this.getOwner();
        if (owner != null){
            if ((entity.isAlliedTo(owner) || entity.is(owner)) && !this.deflected){
                canHit = false;
            }
        }
        if(canHit){
            entity.hurt(this.damageSources().thrown(this, this.getOwner()), this.baseDamage);
            if (!this.level().isClientSide) {
                this.level().broadcastEntityEvent(this, (byte)3);
                this.discard();
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.level().broadcastEntityEvent(this, (byte)3);
            this.discard();
        }
    }

    @Override
    protected void onDeflection(@Nullable Entity entity, boolean deflectedByPlayer) {
        super.onDeflection(entity, deflectedByPlayer);
        this.deflected = true;
    }

    @Override
    protected Item getDefaultItem() {
        return CRItems.MUSKET_BULLET.get();
    }

    public void setBaseDamage(float baseDamage) {
        this.baseDamage = baseDamage;
    }
}
