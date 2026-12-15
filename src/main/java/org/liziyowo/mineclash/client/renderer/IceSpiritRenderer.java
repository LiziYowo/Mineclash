package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.IceSpirit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class IceSpiritRenderer extends GeoEntityRenderer<IceSpirit> {
    public IceSpiritRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<IceSpirit>() {
            @Override
            public ResourceLocation getModelResource(IceSpirit animatable) {
                return MineClash.getGeoModelLocation("ice_spirit");
            }

            @Override
            public ResourceLocation getTextureResource(IceSpirit animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_ice_spirit" : "ice_spirit");
            }

            @Override
            public ResourceLocation getAnimationResource(IceSpirit animatable) {
                return MineClash.getAnimationLocation("ice_spirit");
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(IceSpirit animatable) {
        return 0.0F;
    }
}
