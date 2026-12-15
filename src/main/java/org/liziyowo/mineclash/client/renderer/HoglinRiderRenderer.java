package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.entity.mob.HoglinRider;
import net.minecraft.client.model.PiglinModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class HoglinRiderRenderer extends MobRenderer<HoglinRider, PiglinModel<HoglinRider>> {
    public HoglinRiderRenderer(EntityRendererProvider.Context context) {
        super(context,new PiglinModel<>(context.bakeLayer(ModelLayers.PIGLIN)),0.3F);
    }

    private final ResourceLocation location = ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin.png");

    @Override
    public ResourceLocation getTextureLocation(HoglinRider entity) {
        return location;
    }


}
