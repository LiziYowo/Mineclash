package org.liziyowo.mineclash.client.model;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.building.KingTower;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class KingTowerModel extends GeoModel<KingTower> {
    @Override
    public ResourceLocation getModelResource(KingTower animatable) {
        return MineClash.getGeoModelLocation("crown_tower");
    }

    @Override
    public ResourceLocation getTextureResource(KingTower animatable) {
        return MineClash.getTextureLocation("crown_tower");
    }

    @Override
    public ResourceLocation getAnimationResource(KingTower animatable) {
        return null;
    }
}
