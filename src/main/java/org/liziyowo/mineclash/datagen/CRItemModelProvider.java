package org.liziyowo.mineclash.datagen;

import org.liziyowo.mineclash.CREntities;
import org.liziyowo.mineclash.MineClash;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.client.model.generators.loaders.ItemLayerModelBuilder;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;

public class CRItemModelProvider extends ItemModelProvider {
    public CRItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, MineClash.MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        for (RegistryObject<?> item : CREntities.SPAWN_EGGS.getEntries()) {
            if (item.get() instanceof SpawnEggItem) {
                getBuilder(item.getId().getPath()).parent(getExistingFile(ResourceLocation.withDefaultNamespace("item/template_spawn_egg")));
            }
        }
        generated("musket_bullet", modLoc("item/musket_bullet"));
        generated("wild_shard", modLoc("item/wild_shard"));
    }

    private ItemModelBuilder generated(String name, ResourceLocation... layers) {
        return buildItem(name, "item/generated", 0, layers);
    }

    private ItemModelBuilder buildItem(String name, String parent, int emissivity, ResourceLocation... layers) {
        ItemModelBuilder builder = withExistingParent(name, parent);
        for (int i = 0; i < layers.length; i++) {
            builder = builder.texture("layer" + i, layers[i]);
        }
        if (emissivity > 0) builder = builder.customLoader(ItemLayerModelBuilder::begin).emissive(emissivity, emissivity, 0).renderType("minecraft:translucent", 0).end();
        return builder;
    }
}
