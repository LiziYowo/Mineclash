package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.entity.Tornado;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class TornadoRenderer extends EntityRenderer<Tornado> {
    public TornadoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Tornado entity) {
        return null;
    }
}
