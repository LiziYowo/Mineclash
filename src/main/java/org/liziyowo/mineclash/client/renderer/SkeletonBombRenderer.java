package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.projectile.SkeletonBomb;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SkeletonBombRenderer extends GeoEntityRenderer<SkeletonBomb> {
    public SkeletonBombRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<SkeletonBomb>() {
            @Override
            public ResourceLocation getModelResource(SkeletonBomb animatable) {
                return MineClash.getGeoModelLocation(animatable.isEvolved() ? "evolved_bomb" : "bomb");
            }

            @Override
            public ResourceLocation getTextureResource(SkeletonBomb animatable) {
                return MineClash.getTextureLocation(animatable.isEvolved() ? "evolved_bomber" : "bomber");
            }

            @Override
            public ResourceLocation getAnimationResource(SkeletonBomb animatable) {
                return MineClash.getAnimationLocation("bomb");
            }
        });
    }
}
