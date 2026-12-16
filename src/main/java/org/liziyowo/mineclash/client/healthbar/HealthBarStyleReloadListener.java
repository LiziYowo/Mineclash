package org.liziyowo.mineclash.client.healthbar;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Map;

/**
 * 从 {@code assets/<namespace>/healthbar/styles/*.json} 加载血条样式。
 */
public final class HealthBarStyleReloadListener extends SimpleJsonResourceReloadListener {
    public HealthBarStyleReloadListener() {
        super(new Gson(), "healthbar/styles");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> data, ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        McFontGlyphs.clear();
        HealthBarStyleManager.replace(data);
    }
}
