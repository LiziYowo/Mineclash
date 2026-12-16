package org.liziyowo.mineclash.mixins;

import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 暴露 {@link Font} 中包级的默认字体集查询，供自定义 MC 字形渲染使用。 */
@Mixin(Font.class)
public interface FontInvoker {
    @Invoker("getFontSet")
    FontSet mineclash$getFontSet(ResourceLocation location);
}
