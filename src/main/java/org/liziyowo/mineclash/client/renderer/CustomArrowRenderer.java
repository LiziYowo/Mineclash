package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.entity.projectile.CustomArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class CustomArrowRenderer extends ArrowRenderer<CustomArrow> {

    public CustomArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(CustomArrow entity) {
        return ResourceLocation.withDefaultNamespace("textures/entity/projectiles/spectral_arrow.png");
    }
}
