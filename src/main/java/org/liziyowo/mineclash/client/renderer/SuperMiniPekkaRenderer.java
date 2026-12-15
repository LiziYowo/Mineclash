package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.SuperMiniPekka;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SuperMiniPekkaRenderer extends GeoEntityRenderer<SuperMiniPekka> {
    public SuperMiniPekkaRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<SuperMiniPekka>() {
            @Override
            public ResourceLocation getModelResource(SuperMiniPekka animatable) {
                return MineClash.getGeoModelLocation("mini_pekka");
            }

            @Override
            public ResourceLocation getTextureResource(SuperMiniPekka animatable) {
                return MineClash.getTextureLocation("super_mini_pekka");
            }

            @Override
            public ResourceLocation getAnimationResource(SuperMiniPekka animatable) {
                return MineClash.getAnimationLocation("mini_pekka");
            }
        });
    }
}
