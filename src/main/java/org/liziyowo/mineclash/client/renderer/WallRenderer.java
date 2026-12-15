package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.client.model.WallModel;
import org.liziyowo.mineclash.entity.building.Wall;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class WallRenderer extends GeoEntityRenderer<Wall> {
    public WallRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new WallModel());
    }
}
