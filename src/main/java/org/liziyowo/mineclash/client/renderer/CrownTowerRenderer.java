package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.client.model.CrownTowerModel;
import org.liziyowo.mineclash.entity.building.CrownTower;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.FastColor;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrownTowerRenderer extends GeoEntityRenderer<CrownTower> {
    public CrownTowerRenderer(EntityRendererProvider.Context context) {
        super(context, new CrownTowerModel());
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (bone.getName().equals("flag")) {
            int c = animatable.getTeamColor();
            super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay,
                    FastColor.ARGB32.red(c) / 255.0F, FastColor.ARGB32.green(c) / 255.0F,
                    FastColor.ARGB32.blue(c) / 255.0F, FastColor.ARGB32.alpha(c) / 255.0F);
            return;
        }
        super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
