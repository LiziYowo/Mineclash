package org.liziyowo.mineclash.item;

import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.CREntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = MineClash.MODID)
public class CRCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MineClash.MODID);

    @SubscribeEvent
    public static void buildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(Items.WITHER_SPAWN_EGG);
            event.accept(Items.ENDER_DRAGON_SPAWN_EGG);
            for (DeferredHolder<Item, ? extends Item> item : CREntities.SPAWN_EGGS.getEntries()){
                event.accept(item.get());
            }
        }
    }

}
