package org.liziyowo.mineclash.datagen;

import org.liziyowo.mineclash.MineClash;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = MineClash.MODID)
public class CRDataGenerators {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();

        generator.addProvider(event.includeServer(), new CREntityTypesProvider(output, lookupProvider, existingFileHelper));
        generator.addProvider(event.includeServer(), new CRDamageTypeTagsProvider(output,lookupProvider,existingFileHelper));
        generator.addProvider(event.includeClient(), new CRSoundDefinitionsProvider(output, existingFileHelper));
        generator.addProvider(event.includeClient(), new CRItemModelProvider(output, existingFileHelper));
    }
}
