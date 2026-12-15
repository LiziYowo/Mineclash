package org.liziyowo.mineclash.item;

import net.neoforged.neoforge.registries.DeferredItem;
import org.liziyowo.mineclash.MineClash;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CRItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MineClash.MODID);

    public static final DeferredItem<Item> MUSKET_BULLET = create("musket_bullet");
    public static final DeferredItem<Item> EVOLUTION_SHARD = ITEMS.register("wild_shard", () -> new WildShard(new Item.Properties().stacksTo(64)));


    public static DeferredItem<Item> create(String name) {
        return ITEMS.registerSimpleItem(name);
    }

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
}
