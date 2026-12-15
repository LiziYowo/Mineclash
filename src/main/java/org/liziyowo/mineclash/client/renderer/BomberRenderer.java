package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Bomber;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BomberRenderer extends GeoEntityRenderer<Bomber> {

    public BomberRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Bomber>() {
            @Override
            public ResourceLocation getModelResource(Bomber animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_bomber" : "bomber");
            }

            @Override
            public ResourceLocation getTextureResource(Bomber animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_bomber" : "bomber");
            }

            @Override
            public ResourceLocation getAnimationResource(Bomber animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "evolved_bomber" : "bomber");
            }
        });
    }
}
