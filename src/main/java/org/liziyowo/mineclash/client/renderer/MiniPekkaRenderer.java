package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.MiniPekka;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MiniPekkaRenderer extends GeoEntityRenderer<MiniPekka> {
    public MiniPekkaRenderer(EntityRendererProvider.Context renderManager) {

        super(renderManager, new GeoModel<MiniPekka>() {

            @Override
            public ResourceLocation getModelResource(MiniPekka animatable) {
                return MineClash.getGeoModelLocation(animatable.heroic() ? "heroic_mini_pekka" : "mini_pekka");
            }

            @Override
            public ResourceLocation getTextureResource(MiniPekka animatable) {
                return MineClash.getTextureLocation(animatable.heroic() ? "heroic_mini_pekka" : "mini_pekka");
            }

            @Override
            public ResourceLocation getAnimationResource(MiniPekka animatable) {
                return MineClash.getAnimationLocation("mini_pekka");
            }
        });
    }
}
