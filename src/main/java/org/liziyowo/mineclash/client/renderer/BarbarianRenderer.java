package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Barbarian;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BarbarianRenderer extends GeoEntityRenderer<Barbarian> {

    public BarbarianRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(Barbarian animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_barbarian" : "barbarian");
            }

            @Override
            public ResourceLocation getTextureResource(Barbarian animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_barbarian" : "barbarian");
            }

            @Override
            public ResourceLocation getAnimationResource(Barbarian animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "evolved_barbarian" : "barbarian");
            }
        });
    }
}
