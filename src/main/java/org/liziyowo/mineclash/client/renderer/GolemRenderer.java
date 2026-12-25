package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.Golem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GolemRenderer extends GeoEntityRenderer<Golem> {
    private final float baseShadowRadius;

    public GolemRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel() {
            @Override
            public ResourceLocation getModelResource(GeoAnimatable animatable) {
                return MineClash.getGeoModelLocation("golem");
            }

            @Override
            public ResourceLocation getTextureResource(GeoAnimatable animatable) {
                return MineClash.getTextureLocation("golem");
            }

            @Override
            public ResourceLocation getAnimationResource(GeoAnimatable animatable) {
                return MineClash.getAnimationLocation("golem");
            }
        });
        this.baseShadowRadius = this.shadowRadius;
    }

    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack, Golem animatable, BakedGeoModel model, boolean isReRender, float partialTick, int packedLight, int packedOverlay) {
        super.scaleModelForRender(0.5F + 0.5F*animatable.getSize(), 0.5F + 0.5F*animatable.getSize(), poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    public void render(Golem entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.shadowRadius = entity.getSize() * this.baseShadowRadius;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
