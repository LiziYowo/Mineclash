package org.liziyowo.mineclash.unit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.unit.ClashUnit;
import org.liziyowo.mineclash.network.SyncClashMobDefinitionsPayload;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * ClashMob 数值定义的数据包重载、同步与实体刷新入口。
 */
public final class ClashMobDefinitionEvents {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ClashMobDefinitionEvents() {
    }

    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new DefinitionReloadListener());
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncClashMobDefinitionsPayload payload =
                new SyncClashMobDefinitionsPayload(ClashMobDefinitions.activeDefinitions());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof ClashUnit) {
            ClashMobDefinitions.refreshIfNeeded(event.getEntity());
        }
    }

    /**
     * 扫描 {@code data/<namespace>/clash_mob/*.json}。
     */
    private static final class DefinitionReloadListener extends SimpleJsonResourceReloadListener {
        private static final Gson GSON = new GsonBuilder().create();

        private DefinitionReloadListener() {
            super(GSON, "clash_mob");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> objects,
                             ResourceManager resourceManager,
                             ProfilerFiller profiler) {
            Map<ResourceLocation, ClashMobDefinition> loaded = new HashMap<>();
            objects.forEach((id, json) -> {
                try {
                    ClashMobDefinition definition = ClashMobDefinitions.parse(id, json);
                    ClashMobDefinitions.validate(id, definition);
                    loaded.put(id, definition);
                } catch (RuntimeException e) {
                    LOGGER.error("Failed to load ClashMob definition '{}'", id, e);
                }
            });
            ClashMobDefinitions.applyReload(loaded);
        }
    }
}
