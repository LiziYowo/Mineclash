package org.liziyowo.mineclash.item;

import net.minecraftforge.registries.RegistryObject;
import org.liziyowo.mineclash.MineClash;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public class CRItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MineClash.MODID);

    public static final RegistryObject<Item> MUSKET_BULLET = create("musket_bullet");
    public static final RegistryObject<Item> EVOLUTION_SHARD = ITEMS.register("wild_shard", () -> new WildShard(new Item.Properties().stacksTo(64)));


    public static RegistryObject<Item> create(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
}
