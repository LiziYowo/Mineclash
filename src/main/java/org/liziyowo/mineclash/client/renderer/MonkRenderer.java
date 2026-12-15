package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Monk;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MonkRenderer extends GeoEntityRenderer<Monk> {
    public MonkRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Monk>() {
            @Override
            public ResourceLocation getModelResource(Monk animatable) {
                return MineClash.getGeoModelLocation("monk");
            }

            @Override
            public ResourceLocation getTextureResource(Monk animatable) {
                return MineClash.getTextureLocation(animatable.isSkillActive()?"monk_skill":"monk");
            }

            @Override
            public ResourceLocation getAnimationResource(Monk animatable) {
                return MineClash.getAnimationLocation("monk");
            }
        });
    }
}
