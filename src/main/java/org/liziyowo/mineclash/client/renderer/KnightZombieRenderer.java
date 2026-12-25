package org.liziyowo.mineclash.client.renderer;

import org.liziyowo.mineclash.MineClash;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class KnightZombieRenderer extends ZombieRenderer {
    private static final ResourceLocation GHOUL_LOCATION = MineClash.getLocations(MineClash.TEXTURES_ENTITY,"ghoul.png");

    public KnightZombieRenderer(EntityRendererProvider.Context p_174456_) {
        super(p_174456_);
    }

    @Override
    protected void scale(Zombie livingEntity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(1.2F,1.2F,1.2F);
        super.scale(livingEntity, poseStack, partialTickTime);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie entity) {
        return GHOUL_LOCATION;
    }
}
