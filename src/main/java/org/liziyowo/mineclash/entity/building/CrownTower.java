package org.liziyowo.mineclash.entity.building;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class CrownTower extends Building {

    public CrownTower(EntityType<? extends CrownTower> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Building.createBuildingAttributes()
                .add(Attributes.MAX_HEALTH,125.0D);
    }

    @Override
    public void tick() {
        this.setYRot(this.yRotO);
        this.yHeadRot = this.yRotO;
        this.yBodyRot = this.yRotO;
        super.tick();
    }
}
