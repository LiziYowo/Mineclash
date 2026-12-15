package org.liziyowo.mineclash;

import net.minecraft.client.renderer.entity.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.checkerframework.checker.units.qual.C;
import org.liziyowo.mineclash.client.renderer.*;

@EventBusSubscriber(modid = MineClash.MODID)
public class CREntityRenderers {
    @SubscribeEvent
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(CREntities.KNIGHT_ZOMBIE_ENTITY.get(), KnightZombieRenderer::new);
        event.registerEntityRenderer(CREntities.SKELETON.get(), ClashSkeletonRenderer::new);
        event.registerEntityRenderer(CREntities.SKELETON_SERVANT.get(),SkeletonServantRenderer::new);
        event.registerEntityRenderer(CREntities.ROYAL_RECRUITS.get(), RoyalRecruitsRenderer::new);
        event.registerEntityRenderer(CREntities.HOGLIN_RIDER.get(),HoglinRiderRenderer::new);
        event.registerEntityRenderer(CREntities.CUSTOM_ARROW.get(), CustomArrowRenderer::new);
        event.registerEntityRenderer(CREntities.CROWN_TOWER.get(), CrownTowerRenderer::new);
        event.registerEntityRenderer(CREntities.KING_TOWER.get(), KingTowerRenderer::new);
        event.registerEntityRenderer(CREntities.TOWER_PRINCESS.get(), TowerPrincessRenderer::new);
        event.registerEntityRenderer(CREntities.WALL.get(), WallRenderer::new);
        event.registerEntityRenderer(CREntities.ICE_SPIRIT.get(), IceSpiritRenderer::new);
        event.registerEntityRenderer(CREntities.ELITE_MUSKETEER.get(), EliteMusketeerRenderer::new);
        event.registerEntityRenderer(CREntities.ZAPPIES.get(), ZappiesRenderer::new);
        event.registerEntityRenderer(CREntities.MUSKET_BULLET.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(CREntities.PEKKA.get(),  PekkaRenderer::new);
        event.registerEntityRenderer(CREntities.MINI_PEKKA.get(),  MiniPekkaRenderer::new);
        event.registerEntityRenderer(CREntities.SUPER_MINI_PEKKA.get(), SuperMiniPekkaRenderer::new);
        event.registerEntityRenderer(CREntities.GOLEM.get(),  GolemRenderer::new);
        event.registerEntityRenderer(CREntities.VALKYRIE.get(),  ValkyrieRenderer::new);
        event.registerEntityRenderer(CREntities.TORNADO.get(), TornadoRenderer::new);
        event.registerEntityRenderer(CREntities.MONK.get(), MonkRenderer::new);
        event.registerEntityRenderer(CREntities.MONK_HAND.get(),  MonkHandRenderer::new);
        event.registerEntityRenderer(CREntities.MEGA_KNIGHT.get(), MegaKnightRenderer::new);
        event.registerEntityRenderer(CREntities.GUARD.get(),GuardRenderer::new);
        event.registerEntityRenderer(CREntities.SKELETON_GENERAL.get(), SkeletonGeneralRenderer::new);
        event.registerEntityRenderer(CREntities.WITCH.get(), ClashWitchRenderer::new);
        event.registerEntityRenderer(CREntities.MAGIC_BALL.get(), MagicBallRenderer::new);
        event.registerEntityRenderer(CREntities.BUTTERFLY.get(), ButterflyRenderer::new);
        event.registerEntityRenderer(CREntities.SOULMOTE.get(), NoopRenderer::new);
        event.registerEntityRenderer(CREntities.BOMBER.get(), BomberRenderer::new);
        event.registerEntityRenderer(CREntities.BARBARIAN.get(), BarbarianRenderer::new);
        event.registerEntityRenderer(CREntities.ELITE_BARBARIAN.get(), BarbarianRenderer::new);
        event.registerEntityRenderer(CREntities.BOMB.get(), SkeletonBombRenderer::new);
        event.registerEntityRenderer(CREntities.ICE_BLAST.get(), NoopRenderer::new);
    }
}
