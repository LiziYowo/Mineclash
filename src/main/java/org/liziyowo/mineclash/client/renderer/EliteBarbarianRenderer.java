package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.EliteBarbarian;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class EliteBarbarianRenderer extends GeoEntityRenderer<EliteBarbarian> {
    public EliteBarbarianRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(EliteBarbarian animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_elite_barbarian" : "elite_barbarian");
            }

            @Override
            public ResourceLocation getTextureResource(EliteBarbarian animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_elite_barbarian" : "elite_barbarian");
            }

            @Override
            public ResourceLocation getAnimationResource(EliteBarbarian animatable) {
                return MineClash.getAnimationLocation("barbarian");
            }
        });
    }
}
