package org.liziyowo.mineclash.client.model;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.RoyalRecruits;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RoyalRecruitsModel extends GeoModel<RoyalRecruits> {
    @Override
    public ResourceLocation getModelResource(RoyalRecruits animatable) {
        return MineClash.getLocations(MineClash.GEO_MODELS,"royal_recruits.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(RoyalRecruits animatable) {
        return MineClash.getLocations(MineClash.TEXTURES_ENTITY,((animatable.evolved() ? "evolved_" : "") + "royal_recruits.png"));
    }

    @Override
    public ResourceLocation getAnimationResource(RoyalRecruits animatable) {
        return MineClash.getLocations(MineClash.GEO_ANIMATIONS,"royal_recruits.animation.json");
    }
}
