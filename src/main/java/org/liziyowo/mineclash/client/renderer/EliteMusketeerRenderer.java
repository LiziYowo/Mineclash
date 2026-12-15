package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.EliteMusketeer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class EliteMusketeerRenderer extends GeoEntityRenderer<EliteMusketeer> {
    public EliteMusketeerRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<EliteMusketeer>() {
            @Override
            public ResourceLocation getModelResource(EliteMusketeer animatable) {
                return MineClash.getGeoModelLocation("three_musketeers");
            }

            @Override
            public ResourceLocation getTextureResource(EliteMusketeer animatable) {
                return MineClash.getTextureLocation("three_musketeers_" + animatable.getMusketeerType());
            }

            @Override
            public ResourceLocation getAnimationResource(EliteMusketeer animatable) {
                return MineClash.getAnimationLocation("three_musketeers");
            }
        });
    }

    @Override
    protected float getDeathMaxRotation(EliteMusketeer animatable) {
        return 0.0F;
    }
}
