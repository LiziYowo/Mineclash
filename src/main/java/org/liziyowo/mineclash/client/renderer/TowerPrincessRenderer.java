package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.client.model.TowerPrincessModel;
import org.liziyowo.mineclash.entity.mob.TowerPrincess;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TowerPrincessRenderer extends GeoEntityRenderer<TowerPrincess> {
    public TowerPrincessRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new TowerPrincessModel());
    }
}
