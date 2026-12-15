package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.AbstractBarbarian;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BarbarianRenderer extends GeoEntityRenderer<AbstractBarbarian> {

    public BarbarianRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<AbstractBarbarian>() {
            @Override
            public ResourceLocation getModelResource(AbstractBarbarian animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_barbarian" : "barbarian");
            }

            @Override
            public ResourceLocation getTextureResource(AbstractBarbarian animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_barbarian" : "barbarian");
            }

            @Override
            public ResourceLocation getAnimationResource(AbstractBarbarian animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "evolved_barbarian" : "barbarian");
            }
        });
    }
}
