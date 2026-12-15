package org.liziyowo.mineclash.client.model;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.building.CrownTower;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrownTowerModel extends GeoModel<CrownTower> {
    @Override
    public ResourceLocation getModelResource(CrownTower animatable) {
        return MineClash.getLocations(MineClash.GEO_MODELS,"crown_tower.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CrownTower animatable) {
        return MineClash.getLocations(MineClash.TEXTURES_ENTITY,"crown_tower.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CrownTower animatable) {
        return MineClash.getLocations(MineClash.GEO_ANIMATIONS,"crown_tower.animation.json");
    }


}
