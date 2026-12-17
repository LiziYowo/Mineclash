package org.liziyowo.mineclash.entity.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

public class EliteBarbarian extends AbstractBarbarian{

    public EliteBarbarian(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getPreAttackTicks() {
        return 10;
    }

    @Override
    protected int getPostAttackTicks() {
        return 9;
    }

}
