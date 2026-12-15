package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.SkeletonGeneral;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SkeletonGeneralRenderer extends GeoEntityRenderer<SkeletonGeneral> {
    public SkeletonGeneralRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<SkeletonGeneral>() {
            @Override
            public ResourceLocation getModelResource(SkeletonGeneral animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "general_gerry" : "skeleton");
            }

            @Override
            public ResourceLocation getTextureResource(SkeletonGeneral animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "general_gerry" : "skeleton");
            }

            @Override
            public ResourceLocation getAnimationResource(SkeletonGeneral animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "general_gerry" : "skeleton");
            }
        });
        this.withScale(1.1f);
    }
}
