package org.liziyowo.mineclash.client.model;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.building.Wall;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class WallModel extends GeoModel<Wall> {
    @Override
    public ResourceLocation getModelResource(Wall animatable) {
        return MineClash.getGeoModelLocation("wall");
    }

    @Override
    public ResourceLocation getTextureResource(Wall animatable) {
        return ResourceLocation.withDefaultNamespace("textures/block/reinforced_deepslate_side.png");
    }

    @Override
    public ResourceLocation getAnimationResource(Wall animatable) {
        return null;
    }
}
