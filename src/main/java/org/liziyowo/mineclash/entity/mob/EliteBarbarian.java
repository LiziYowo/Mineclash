package org.liziyowo.mineclash.entity.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class EliteBarbarian extends AbstractBarbarian{

    public EliteBarbarian(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ClashMob.createAttributes()
                .add(Attributes.MAX_HEALTH, 54.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75D);
    }

    @Override
    protected int getPreAttackTicks() {
        return 10;
    }

    @Override
    protected int getPostAttackTicks() {
        return 9;
    }

    @Override
    protected double getAttackRange() {
        return 1.2D;
    }
}
