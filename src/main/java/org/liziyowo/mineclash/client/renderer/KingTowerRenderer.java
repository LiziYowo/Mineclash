package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.client.model.KingTowerModel;
import org.liziyowo.mineclash.entity.building.KingTower;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class KingTowerRenderer extends GeoEntityRenderer<KingTower> {

    public KingTowerRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new KingTowerModel());
    }
}
