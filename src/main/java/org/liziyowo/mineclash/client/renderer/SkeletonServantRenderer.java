package org.liziyowo.mineclash.client.renderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SkeletonServantRenderer extends GeoEntityRenderer<SkeletonServant> {
    public SkeletonServantRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<SkeletonServant>() {
            @Override
            public ResourceLocation getModelResource(SkeletonServant animatable) {
                return MineClash.getGeoModelLocation("skeleton");
            }

            @Override
            public ResourceLocation getTextureResource(SkeletonServant animatable) {
                // 治疗者骷髅用普通骷髅纹理（紫色雾气由体积特效呈现，而非换皮）
                if (animatable.isShadow()) return MineClash.getTextureLocation("shadow_skeleton");
                return MineClash.getTextureLocation("skeleton");
            }

            @Override
            public ResourceLocation getAnimationResource(SkeletonServant animatable) {
                return MineClash.getAnimationLocation("skeleton");
            }
        });
    }

    @Override
    public @Nullable RenderType getRenderType(SkeletonServant animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        if (animatable.isShadow()){return RenderType.entityTranslucent(getGeoModel().getTextureResource(animatable));}
        else {return super.getRenderType(animatable,texture,bufferSource,partialTick);}
    }
}
