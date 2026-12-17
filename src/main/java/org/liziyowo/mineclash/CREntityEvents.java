package org.liziyowo.mineclash;

import org.liziyowo.mineclash.util.StatusEffectUtils;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Vex;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.liziyowo.mineclash.datagen.CRDamageTypeTagsProvider;
import org.liziyowo.mineclash.datagen.CREntityTypesProvider;
import net.minecraft.tags.DamageTypeTags;
import org.liziyowo.mineclash.api.LevelMode;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.liziyowo.mineclash.entity.ai.WitchTargeting;
import org.liziyowo.mineclash.entity.ai.SquadCombat;
import org.liziyowo.mineclash.entity.ai.SquadRelations;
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
        if (causer != null && causer != entity && (causer instanceof ClashMob || CRLeveled.controller(causer) != null)
                && SquadRelations.sameSide(causer, entity)) {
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
        DamageSource source = event.getSource();
        float damage = event.getNewDamage();
        double multiplier = CRLeveled.multiplier(entity);
        boolean fromCard = CRLeveled.mode(entity) == LevelMode.CARD;
        // 卡牌的生命和盾都以 1 级值保存。先把本次伤害换回 1 级，再扣盾、扣血。
        // 老刷怪蛋保留原来的顺序，已经由外部模组缩放的单位倍率恒为 1。
        if (fromCard) damage /= multiplier;
        if (damage > 0 && entity instanceof ShieldedMob shield
                && shield.canShieldBlock(source) && !shield.isShieldBroken()) {
            float before = shield.getShieldHealth();
            boolean carry = damage >= before && shield.damagePassOn(source);
            shield.shieldDamage(damage, source);
            damage = carry ? damage - before : 0;
        }
        event.setNewDamage(fromCard ? damage : (float) (damage / multiplier));
    }

    /**
     * 召唤物继承召唤者的等级：唤魔者召唤恼鬼时原版会先 {@code setOwner} 再加入世界，
     * 因此入世界时直接把 owner 的等级复制过来，让恼鬼与唤魔者处于同一等级压制档位。
     */
    @SubscribeEvent
    public static void onSummonedEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof Vex vex)) return;
        Mob owner = vex.getOwner();
        if (owner != null) {
            CRLeveled.set(vex, CRLeveled.of(owner));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof FallingBlockEntity falling)) return;

        if (!falling.getPersistentData().getBoolean("SmashRisingBlock")) return;

        if (falling.onGround() && falling.tickCount > 5) {
            falling.discard();
        }
    }

    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof SkeletonServant soldier)
            SquadCombat.onHit(soldier, event.getEntity());
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        LivingEntity proposed = event.getNewAboutToBeSetTarget();
        if (proposed == null) return;
        if (SquadRelations.shadow(proposed) || (mob instanceof ClashMob && SquadRelations.sameSide(mob, proposed))) {
            event.setCanceled(true);
            return;
        }
        LivingEntity chosen = WitchTargeting.choose(mob, proposed);
        if (chosen != proposed) {
            event.setNewAboutToBeSetTarget(chosen);
        }
    }
}
