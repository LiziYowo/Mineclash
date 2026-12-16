package org.liziyowo.mineclash.mixins;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

/** 读取字体贴图状态中的 ResourceLocation。 */
@Mixin(RenderStateShard.TextureStateShard.class)
public interface TextureStateAccessor {
    @Accessor("texture")
    Optional<ResourceLocation> mineclash$getTexture();
}
