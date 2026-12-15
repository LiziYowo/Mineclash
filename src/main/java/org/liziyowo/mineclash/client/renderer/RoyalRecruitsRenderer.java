package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.client.model.RoyalRecruitsModel;
import org.liziyowo.mineclash.entity.mob.RoyalRecruits;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RoyalRecruitsRenderer extends GeoEntityRenderer<RoyalRecruits> {
    public RoyalRecruitsRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new RoyalRecruitsModel());
    }
}
