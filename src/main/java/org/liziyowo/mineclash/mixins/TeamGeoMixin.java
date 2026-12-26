// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.liziyowo.mineclash.api.TeamColors;
import org.liziyowo.mineclash.client.TeamMasks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/** Apply only to registered MineClash skins, before glow layers. Never modify shared GeoBone state. */
@Pseudo @Mixin(targets="software.bernie.geckolib.renderer.GeoEntityRenderer", remap=false)
public abstract class TeamGeoMixin {
    @SuppressWarnings("unchecked")
    @Inject(method="applyRenderLayers(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/Entity;" +
            "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;" +
            "Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;FII)V",
            at=@At("HEAD"), remap=false)
    private void mineclash$uniform(PoseStack stack, Entity entity, BakedGeoModel model, RenderType original,
                              MultiBufferSource buffers, VertexConsumer vertices, float delta, int light,
                              int overlay, CallbackInfo ci) {
        if (TeamColors.shared() || !(entity instanceof LivingEntity unit) || vertices == null || unit.isInvisible()
                || !(entity instanceof GeoAnimatable anim)) return;
        if (!TeamColors.supports(unit)) return;
        var renderer = (GeoRenderer<GeoAnimatable>)(Object)this;
        var source = renderer.getTextureLocation(anim);
        var mask = TeamMasks.maskFor(source);
        if (mask == null) return;
        int rgb = TeamMasks.color(source, TeamColors.synced(unit));
        if (rgb < 0) return;
        int color = FastColor.ARGB32.multiply(TeamMasks.pigment(rgb), renderer.getRenderColor(anim,delta,light).argbInt());
        RenderType layer = (color >>> 24) < 255 ? RenderType.entityTranslucent(mask) : RenderType.entityCutoutNoCull(mask);
        renderer.reRender(model,stack,buffers,anim,layer,buffers.getBuffer(layer),delta,light,overlay,color);
    }
}
