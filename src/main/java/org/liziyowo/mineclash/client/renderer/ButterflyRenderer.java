package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.Butterfly;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ButterflyRenderer extends GeoEntityRenderer<Butterfly> {
    public ButterflyRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Butterfly>() {
            @Override
            public ResourceLocation getModelResource(Butterfly animatable) {
                return MineClash.getGeoModelLocation("butterfly");
            }

            @Override
            public ResourceLocation getTextureResource(Butterfly animatable) {
                return MineClash.getTextureLocation("butterfly");
            }

            @Override
            public ResourceLocation getAnimationResource(Butterfly animatable) {
                return MineClash.getAnimationLocation("butterfly");
            }
        });
        this.addRenderLayer(new ButterflyGlowLayer(this));
    }

    @Override
    public @Nullable RenderType getRenderType(Butterfly animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(MineClash.getTextureLocation("butterfly"));
    }
}
