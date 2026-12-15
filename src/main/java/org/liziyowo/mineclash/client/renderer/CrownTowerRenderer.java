package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.client.model.CrownTowerModel;
import org.liziyowo.mineclash.entity.building.CrownTower;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrownTowerRenderer extends GeoEntityRenderer<CrownTower> {
    public CrownTowerRenderer(EntityRendererProvider.Context context) {
        super(context, new CrownTowerModel());
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        if (bone.getName().equals("flag")) {
            int c = animatable.getTeamColor();
            super.renderCubesOfBone(poseStack, bone,  buffer, packedLight, packedOverlay, c);
            return;
        }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
    }
}
