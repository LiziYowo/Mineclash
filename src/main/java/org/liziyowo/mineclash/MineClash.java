package org.liziyowo.mineclash;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.item.CRItems;
import org.liziyowo.mineclash.network.CRPayloads;
import org.liziyowo.mineclash.network.OpenMobEditorPayload;
import org.liziyowo.mineclash.unit.ClashMobDefinitionEvents;
import org.liziyowo.mineclash.unit.ClashUnit;

import java.util.Locale;

@Mod(MineClash.MODID)
public class MineClash
{
    public static final String MODID = "mineclash";
    public static final String AUTHOR = "LiziYowo";
    public static final String TEXTURES_ENTITY = "textures/entity/";
    public static final String GEO_MODELS = "geo/";
    public static final String GEO_ANIMATIONS = "animations/";

    public MineClash(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.addListener(ClashMobDefinitionEvents::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(ClashMobDefinitionEvents::onDatapackSync);
        MinecraftForge.EVENT_BUS.addListener(ClashMobDefinitionEvents::onEntityTick);

        context.registerConfig(ModConfig.Type.CLIENT, CRConfig.CLIENT_SPEC);

        CRPayloads.register();
        modEventBus.addListener(ClashUnit.Registration::onEntityAttributeCreation);
        modEventBus.addListener(CRAttributes::onAttributeModification);

        CRAttributes.ATTRIBUTES.register(modEventBus);
        CRItems.ITEMS.register(modEventBus);
        CREntities.SPAWN_EGGS.register(modEventBus);
        CRSoundEvents.SOUND_EVENTS.register(modEventBus);
        CREntities.ENTITY_TYPES.register(modEventBus);
        CREffects.MOB_EFFECTS.register(modEventBus);
    }

    public static ResourceLocation prefix(String name) {
        return ResourceLocation.fromNamespaceAndPath(MODID, name.toLowerCase(Locale.ROOT));
    }

    public static ResourceLocation getLocations(String path, String name) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path + name);
    }

    public static ResourceLocation getTextureLocation(String name) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "textures/entity/" + name + ".png");
    }

    public static ResourceLocation getGeoModelLocation(String name) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "geo/" + name + ".geo.json");
    }

    public static ResourceLocation getAnimationLocation(String name) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "animations/" + name + ".animation.json");
    }

    /**
     * 原版调试棒（debug_stick）右键任意生物时打开调试编辑界面。
     */
    @SubscribeEvent
    public void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.DEBUG_STICK) || !(event.getTarget() instanceof LivingEntity mob)) {
            return;
        }
        event.setCanceled(true);
        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
            CRPayloads.sendToPlayer(serverPlayer, new OpenMobEditorPayload(mob.getId()));
        }
    }
}
