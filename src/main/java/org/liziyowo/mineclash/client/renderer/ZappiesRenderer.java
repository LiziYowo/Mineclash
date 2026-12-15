package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Zappies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ZappiesRenderer extends GeoEntityRenderer<Zappies> {
    public ZappiesRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<Zappies>() {
            @Override
            public ResourceLocation getModelResource(Zappies animatable) {
                return MineClash.getGeoModelLocation("zappies");
            }

            @Override
            public ResourceLocation getTextureResource(Zappies animatable) {
                return MineClash.getTextureLocation("zappies");
            }

            @Override
            public ResourceLocation getAnimationResource(Zappies animatable) {
                return MineClash.getAnimationLocation("zappies");
            }
        });
    }

    @Override
    public @Nullable RenderType getRenderType(Zappies animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(MineClash.getTextureLocation("zappies"));
    }

    @Override
    protected float getDeathMaxRotation(Zappies animatable) {
        return 0.0f;
    }
}
