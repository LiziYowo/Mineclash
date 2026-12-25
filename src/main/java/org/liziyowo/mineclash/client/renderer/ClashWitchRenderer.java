package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.entity.mob.ClashWitch;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ClashWitchRenderer extends GeoEntityRenderer<ClashWitch> {
    public ClashWitchRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GeoModel<ClashWitch>() {
            @Override
            public ResourceLocation getModelResource(ClashWitch animatable) {
                return MineClash.getGeoModelLocation(animatable.evolved() ? "evolved_witch" : "witch");
            }

            @Override
            public ResourceLocation getTextureResource(ClashWitch animatable) {
                return MineClash.getTextureLocation(animatable.evolved() ? "evolved_witch" : "witch");
            }

            @Override
            public ResourceLocation getAnimationResource(ClashWitch animatable) {
                return MineClash.getAnimationLocation("witch");
            }
        });
    }

    /**
     * 蓄力前开启左手骨骼的矩阵追踪，使 renderRecursively 在渲染时记录其世界矩阵，
     * 供 {@link #postRender} 据动画后的手掌坐标把蓄力光球对齐到手上（否则只取固定偏移，会与动画脱节）。
     */
    @Override
    public void preRender(PoseStack poseStack, ClashWitch animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        this.getGeoModel().getBone("LeftArm").ifPresent(b -> b.setTrackingMatrices(true));
    }

    /**
     * 渲染后把动画后的左手掌世界坐标写回实体，客户端 tick 推送蓄力光球时据此对齐。
     * 锚点取 LeftArm 骨本地坐标下沿更靠下处（pivot 之下约 11.5 单位，即手掌下方悬空），
     * 随攻击动画旋转而摆动；放在手臂网格之外，避免光球被包在手臂里被深度遮挡裁掉而“不渲染”。
     */
    @Override
    public void postRender(PoseStack poseStack, ClashWitch animatable, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.postRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        this.getGeoModel().getBone("LeftArm").ifPresent(arm -> {
            Matrix4f world = arm.getWorldSpaceMatrix();
            Vector4f palm = world.transform(new Vector4f(0.0F, -11.5F, 0.0F, 1.0F));
            Vec3 anchor = new Vec3(palm.x(), palm.y(), palm.z());
            // 仅采纳合法且离实体不远的坐标：矩阵未就绪/异常时锚点会退化到世界原点附近，
            // 此时交回实体的固定估算点（palmAnchor）更稳妥，避免光球被丢到世界外。
            if (Double.isFinite(anchor.x) && Double.isFinite(anchor.y) && Double.isFinite(anchor.z)
                    && anchor.distanceToSqr(animatable.position()) < 64.0D) {
                animatable.setChargeOrbAnchor(anchor);
            }
        });
    }
}
