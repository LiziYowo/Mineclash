package org.liziyowo.mineclash.entity.building;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class Wall extends Building{
    public Wall(EntityType<? extends Wall> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Building.createBuildingAttributes()
                .add(Attributes.MAX_HEALTH,500.0D);
    }

    @Override
    public void tick() {
        this.setYRot(0);
        this.yHeadRot = this.yRotO;
        this.yBodyRot = this.yRotO;
        super.tick();
    }
}
