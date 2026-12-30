package org.liziyowo.mineclash;

import org.liziyowo.mineclash.api.TeamColors;
import org.liziyowo.mineclash.card.CardDeployment;
import org.liziyowo.mineclash.entity.ai.SummonTeams;
import org.liziyowo.mineclash.entity.ai.CardTargeting;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Vex;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.liziyowo.mineclash.datagen.CRDamageTypeTagsProvider;
import org.liziyowo.mineclash.datagen.CREntityTypesProvider;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.liziyowo.mineclash.entity.ai.WitchTargeting;
import org.liziyowo.mineclash.entity.ai.SquadCombat;
import org.liziyowo.mineclash.entity.ai.SquadRelations;
import org.liziyowo.mineclash.entity.health.HealthLayers;
import org.liziyowo.mineclash.entity.mob.*;

@EventBusSubscriber(modid = MineClash.MODID/*,bus = EventBusSubscriber.Bus.MOD*/)
public class CREntityEvents {
    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event){
        float rawDamage = event.getAmount();
        float fixedDamage = rawDamage;
        Entity causer = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity entity = event.getEntity();
        // 武器在前摇中换队，或法球在半路遇上己方新一波小骷髅，也不能结算友伤。
        if (causer != null && causer != entity && (causer instanceof LivingEntity living && TeamColors.supports(living) || CRLeveled.controller(causer) != null)
                && SquadRelations.sameSide(causer, entity)) {
            event.setCanceled(true);
            return;
        }
        if (causer instanceof ClashMob unit && CardTargeting.controlled(unit)
                && entity instanceof net.minecraft.world.entity.player.Player player
                && CardTargeting.protectedTarget(unit, player)) {
            event.setCanceled(true);
            return;
        }
        if (causer != null){
            if (causer.getType().is(CREntityTypesProvider.BUILDING_DESTROYERS)){
                if (entity.getType().is(CREntityTypesProvider.BUILDINGS)){
                    fixedDamage *= 2.0f;
                }
            }
        }
        if (entity.getType().is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES) && event.getSource().is(DamageTypeTags.IS_FREEZING)){
            event.setCanceled(true);
        }
        if (entity instanceof LivingEntity livingEntity
                && event.getSource().is(DamageTypeTags.IS_FIRE)
                && StatusEffectUtils.isFrozen(livingEntity)) {
            StatusEffectUtils.meltFreeze(livingEntity);
        }
        if ((entity.getType().is(CREntityTypesProvider.CONDUCTIVE) || entity.isInWaterRainOrBubble()) && event.getSource().is(CRDamageTypeTagsProvider.IS_ELECTRIC)){
            fixedDamage *= 2.0f;
        }
        float multiplier = 1.0f;
        if (causer != null){
            multiplier = (float) CRLeveled.multiplier(causer);
        }else if (direct != null){
            multiplier = (float) CRLeveled.multiplier(direct);
        }
        fixedDamage *= multiplier;
        fixedDamage = Math.min(fixedDamage, 340000000000000000000000000000000000000F);
        event.setAmount(fixedDamage);
    }

    @SubscribeEvent
    public static void preLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        event.setNewDamage(HealthLayers.absorb(HealthLayers.layers(entity), event.getSource(),
                event.getNewDamage(), CRLeveled.multiplier(entity)));
    }

    /**
     * 召唤物继承召唤者的等级：唤魔者召唤恼鬼时原版会先 {@code setOwner} 再加入世界，
     * 因此入世界时直接把 owner 的等级复制过来，让恼鬼与唤魔者处于同一等级压制档位。
     */
    @SubscribeEvent
    public static void onSummonedEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Mob mob) SummonTeams.joined(mob);
        if (!(event.getEntity() instanceof Vex vex)) return;
        Mob owner = vex.getOwner();
        if (owner != null) {
            CRLeveled.set(vex, CRLeveled.of(owner));
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Mob mob) SummonTeams.removed(mob);
    }

    @SubscribeEvent
    public static void beforeTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide) {
            SummonTeams.sync(mob);
            if (TeamColors.supports(mob) && mob.getTarget() != null && SquadRelations.sameSide(mob, mob.getTarget())) {
                mob.setTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof Mob mob && TeamColors.tracks(mob)) TeamColors.refresh(mob);
        if (event.getEntity() instanceof LivingEntity living) CardDeployment.expire(living);
        if (event.getEntity() instanceof ClashMob unit) CardTargeting.tick(unit);
        if (!(event.getEntity() instanceof FallingBlockEntity falling)) return;

        if (!falling.getPersistentData().getBoolean("SmashRisingBlock")) return;

        if (falling.onGround() && falling.tickCount > 5) {
            falling.discard();
        }
    }

    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0) return;
        CardTargeting.onHit(event.getSource(), event.getEntity());
        if (event.getSource().getEntity() instanceof SkeletonServant soldier)
            SquadCombat.onHit(soldier, event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.isCanceled()) return;
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        LivingEntity proposed = event.getNewAboutToBeSetTarget();
        if (proposed == null) return;
        if (SquadRelations.shadow(proposed) || (TeamColors.supports(mob) && SquadRelations.sameSide(mob, proposed))) {
            event.setCanceled(true);
            return;
        }
        if (mob instanceof ClashMob unit) {
            if (!unit.canTargetByState(proposed)) {
                event.setNewAboutToBeSetTarget(CardTargeting.afterHeightVeto(unit));
                return;
            }
            if (CardTargeting.controlled(unit)) {
                // Both selectors already chose a concrete target. Do not divert a player
                // order to a closer member of a witch or skeleton formation.
                if (CardTargeting.protectedTarget(unit, proposed)) event.setNewAboutToBeSetTarget(null);
                return;
            }
        }
        LivingEntity chosen = WitchTargeting.choose(mob, proposed);
        if (chosen != proposed) {
            event.setNewAboutToBeSetTarget(chosen);
        }
    }
}
