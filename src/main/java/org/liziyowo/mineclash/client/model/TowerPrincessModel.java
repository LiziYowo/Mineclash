package org.liziyowo.mineclash.client.model;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.TowerPrincess;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TowerPrincessModel extends GeoModel<TowerPrincess> {
    @Override
    public ResourceLocation getModelResource(TowerPrincess animatable) {
        return MineClash.getGeoModelLocation("tower_princess");
    }

    @Override
    public ResourceLocation getTextureResource(TowerPrincess animatable) {
        return MineClash.getTextureLocation("tower_princess");
    }

    @Override
    public ResourceLocation getAnimationResource(TowerPrincess animatable) {
        return null;
    }
}
