package org.liziyowo.mineclash;

import org.liziyowo.mineclash.api.CardLevelApi;
import org.liziyowo.mineclash.card.CardAttachments;
import org.liziyowo.mineclash.card.CardCommand;
import org.liziyowo.mineclash.card.CardDefinitionEvents;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.liziyowo.mineclash.effect.CREffects;
import org.liziyowo.mineclash.item.CRItems;
import org.liziyowo.mineclash.network.CRPayloads;
import org.liziyowo.mineclash.network.ServerPayloadHandler;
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

    public MineClash(IEventBus modEventBus, ModContainer modContainer) {
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent event) ->
                event.getDispatcher().register(net.minecraft.commands.Commands.literal(MODID)
                        .then(TeamColorCommand.branch())
                        .then(CardCommand.branch())));
        NeoForge.EVENT_BUS.addListener(ClashMobDefinitionEvents::onAddReloadListener);
        NeoForge.EVENT_BUS.addListener(ClashMobDefinitionEvents::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(ClashMobDefinitionEvents::onEntityTick);
        NeoForge.EVENT_BUS.addListener(CardDefinitionEvents::onAddReloadListener);
        NeoForge.EVENT_BUS.addListener(CardDefinitionEvents::onDatapackSync);

        modContainer.registerConfig(ModConfig.Type.CLIENT, CRConfig.CLIENT_SPEC);

        modEventBus.addListener(CRPayloads::register);
        modEventBus.addListener(CardLevelApi::advertise);
        modEventBus.addListener(ClashUnit.Registration::onEntityAttributeCreation);
        modEventBus.addListener(CRAttributes::onAttributeModification);

        CRAttributes.ATTRIBUTES.register(modEventBus);
        CardAttachments.ATTACHMENT_TYPES.register(modEventBus);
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
            ServerPayloadHandler.openEditor(serverPlayer, mob);
        }
    }
}
