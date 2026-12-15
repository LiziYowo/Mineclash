package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Pekka;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PekkaRenderer extends GeoEntityRenderer<Pekka> {
    public PekkaRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Pekka>() {
            @Override
            public ResourceLocation getModelResource(Pekka animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_pekka" : "pekka");
            }

            @Override
            public ResourceLocation getTextureResource(Pekka animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_pekka" : "pekka");
            }

            @Override
            public ResourceLocation getAnimationResource(Pekka animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "evolved_pekka" : "pekka");
            }
        });
        this.addRenderLayer(new PekkaGlowLayer(this));
    }
}
