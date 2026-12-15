package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Valkyrie;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ValkyrieRenderer extends GeoEntityRenderer<Valkyrie> {
    public ValkyrieRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Valkyrie>() {
            @Override
            public ResourceLocation getModelResource(Valkyrie animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_valkyrie" : "valkyrie");
            }

            @Override
            public ResourceLocation getTextureResource(Valkyrie animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_valkyrie" : "valkyrie");
            }

            @Override
            public ResourceLocation getAnimationResource(Valkyrie animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "evolved_valkyrie" : "valkyrie");
            }
        });
    }
}
