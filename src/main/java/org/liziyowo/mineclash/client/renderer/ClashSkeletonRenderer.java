package org.liziyowo.mineclash.client.renderer;

import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.ClashSkeleton;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ClashSkeletonRenderer extends GeoEntityRenderer<ClashSkeleton> {
    public ClashSkeletonRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<ClashSkeleton>() {
            @Override
            public ResourceLocation getModelResource(ClashSkeleton animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_skeleton" : "skeleton");
            }

            @Override
            public ResourceLocation getTextureResource(ClashSkeleton animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_skeleton" : "skeleton");
            }

            @Override
            public ResourceLocation getAnimationResource(ClashSkeleton animatable) {
                return MineClash.getAnimationLocation("skeleton");
            }
        });
    }
}
