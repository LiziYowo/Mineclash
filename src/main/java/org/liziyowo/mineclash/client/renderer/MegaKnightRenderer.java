package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.MegaKnight;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MegaKnightRenderer extends GeoEntityRenderer<MegaKnight> {
    public MegaKnightRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<MegaKnight>() {
            @Override
            public ResourceLocation getModelResource(MegaKnight animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_mega_knight" : "mega_knight");
            }

            @Override
            public ResourceLocation getTextureResource(MegaKnight animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_mega_knight" : "mega_knight");
            }

            @Override
            public ResourceLocation getAnimationResource(MegaKnight animatable) {
                return MineClash.getAnimationLocation(animatable.evolved() ? "evolved_mega_knight" : "mega_knight");
            }
        });
    }
}
