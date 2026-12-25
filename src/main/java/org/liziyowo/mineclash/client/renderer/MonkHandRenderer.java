package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.MonkHand;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MonkHandRenderer extends GeoEntityRenderer<MonkHand> {
    public MonkHandRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<MonkHand>() {
            @Override
            public ResourceLocation getModelResource(MonkHand animatable) {
                return MineClash.getGeoModelLocation("monk_hand");
            }

            @Override
            public ResourceLocation getTextureResource(MonkHand animatable) {
                return MineClash.getTextureLocation("monk_hand");
            }

            @Override
            public ResourceLocation getAnimationResource(MonkHand animatable) {
                return MineClash.getAnimationLocation("monk_hand");
            }
        });
    }

    @Override
    public @Nullable RenderType getRenderType(MonkHand animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(MineClash.getTextureLocation("monk_hand"));
    }
}
