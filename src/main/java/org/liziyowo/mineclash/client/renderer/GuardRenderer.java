package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.AbstractClashSkeleton;
import org.liziyowo.mineclash.entity.mob.Guard;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GuardRenderer extends GeoEntityRenderer<Guard> {
    public GuardRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Guard>() {
            @Override
            public ResourceLocation getModelResource(Guard animatable) {
                return MineClash.getGeoModelLocation("guard");
            }

            @Override
            public ResourceLocation getTextureResource(Guard animatable) {
                return MineClash.getTextureLocation("guard");
            }

            @Override
            public ResourceLocation getAnimationResource(Guard animatable) {
                return MineClash.getAnimationLocation("guard");
            }
        });
    }
}
