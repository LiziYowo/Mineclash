package org.liziyowo.mineclash.mixins;

import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 读取字体 RenderType 的 CompositeState，用于找到字形所在的字体贴图。 */
@Mixin(targets = "net.minecraft.client.renderer.RenderType$CompositeRenderType")
public interface RenderTypeStateAccessor {
    @Accessor("state")
    RenderType.CompositeState mineclash$getState();
}
