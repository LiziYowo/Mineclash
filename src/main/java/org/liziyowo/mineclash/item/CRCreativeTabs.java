package org.liziyowo.mineclash.item;

import net.minecraftforge.fml.common.Mod;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.CREntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

@Mod.EventBusSubscriber(modid = MineClash.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CRCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MineClash.MODID);

    @SubscribeEvent
    public static void buildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(Items.WITHER_SPAWN_EGG);
            event.accept(Items.ENDER_DRAGON_SPAWN_EGG);
            for (RegistryObject<? extends Item> item : CREntities.SPAWN_EGGS.getEntries()){
                event.accept(item.get());
            }
        }
    }

}
