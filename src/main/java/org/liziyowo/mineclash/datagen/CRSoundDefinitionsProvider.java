package org.liziyowo.mineclash.datagen;

import org.liziyowo.mineclash.CRSoundEvents;
import org.liziyowo.mineclash.MineClash;
import net.minecraft.data.PackOutput;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.SoundDefinition;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;
import net.neoforged.neoforge.registries.DeferredHolder;

public class CRSoundDefinitionsProvider extends SoundDefinitionsProvider {

    public CRSoundDefinitionsProvider(PackOutput output , ExistingFileHelper existingFileHelper) {
        super(output, MineClash.MODID, existingFileHelper);
    }

    @Override
    public void registerSounds() {
        generateNewSound(CRSoundEvents.THREE_MUSKETEERS_ATTACK,"entity/three_musketeers/attack",3);
        generateNewSound(CRSoundEvents.THREE_MUSKETEERS_FIRE, "entity/three_musketeers/fire",3);
        generateNewSound(CRSoundEvents.MUSKET_RELOAD, "entity/musket/reload");
        generateNewSound(CRSoundEvents.KNIGHT_SHIELD,"entity/knight/shield");
        generateNewSound(CRSoundEvents.RECRUITS_CHARGE,"entity/royal_recruits/charge");
        generateNewSound(CRSoundEvents.RECRUITS_SHIELD_BREAK,"entity/royal_recruits/shield_break");
        generateNewSound(CRSoundEvents.SPIRITS_ATTACK,"entity/spirits/attack");
        generateNewSound(CRSoundEvents.ICE_SPIRIT_EXPLODE,"entity/spirits/ice/explode");
        generateNewSound(CRSoundEvents.ICE_SPIRIT_DEATH,"entity/spirits/ice/death",2);
        generateNewSound(CRSoundEvents.ZAPPIES_DEATH,"entity/zappies/death");
        generateNewSound(CRSoundEvents.ZAP_ATTACK,"entity/zap/attack",2);
        generateNewSound(CRSoundEvents.NEWSPAPER_RIP,"entity/newspaper_zombie/paperrip",4);
        generateNewSound(CRSoundEvents.NEWSPAPER_ENRAGE,"entity/newspaper_zombie/enrage",2);
        generateNewSound(CRSoundEvents.NEWSPAPER_RAGE,"entity/newspaper_zombie/rage",3);
        generateNewSound(CRSoundEvents.PEKKA_ATTACK,"entity/pekka/attack");
        generateNewSound(CRSoundEvents.PEKKA_HIT,"entity/pekka/hit");
        generateNewSound(CRSoundEvents.PEKKA_STEP,"entity/pekka/step");
        generateNewSound(CRSoundEvents.PEKKA_DEATH,"entity/pekka/death");
        generateNewSound(CRSoundEvents.EVOLVED_PEKKA_ATTACK,"entity/pekka/evolution/attack");
        generateNewSound(CRSoundEvents.EVOLVED_PEKKA_HIT,"entity/pekka/evolution/hit");
        generateNewSound(CRSoundEvents.EVOLVED_PEKKA_HEAL,"entity/pekka/evolution/heal");
        generateNewSound(CRSoundEvents.EVOLVED_PEKKA_STEP,"entity/pekka/evolution/step");
        generateNewSound(CRSoundEvents.MINI_PEKKA_ATTACK,"entity/mini_pekka/attack");
        generateNewSound(CRSoundEvents.MINI_PEKKA_HIT,"entity/mini_pekka/hit");
        generateNewSound(CRSoundEvents.MINI_PEKKA_STEP,"entity/mini_pekka/step");
        generateNewSound(CRSoundEvents.HERO_MINI_PEKKA_BOOST,"entity/mini_pekka/hero/boost");
        generateNewSound(CRSoundEvents.HERO_MINI_PEKKA_SKILL,"entity/mini_pekka/hero/skill",3);
        generateNewSound(CRSoundEvents.SUPER_MINI_PEKKA_ATTACK,"entity/mini_pekka/super/attack");
        generateNewSound(CRSoundEvents.GOLEM_ATTACK,"entity/golem/attack");
        generateNewSound(CRSoundEvents.GOLEM_HIT,"entity/golem/hit");
        generateNewSound(CRSoundEvents.GOLEM_STEP,"entity/golem/step");
        generateNewSound(CRSoundEvents.GOLEM_DEATH,"entity/golem/death");
        generateNewSound(CRSoundEvents.VALKYRIE_ATTACK,"entity/valkyrie/attack",7);
        generateNewSound(CRSoundEvents.VALKYRIE_HIT,"entity/valkyrie/hit");
        generateNewSound(CRSoundEvents.VALKYRIE_STEP,"entity/valkyrie/step");
        generateNewSound(CRSoundEvents.EVOLVED_VALKYRIE_ATTACK,"entity/valkyrie/evolution/attack",5);
        generateNewSound(CRSoundEvents.MONK_ATTACK,"entity/monk/attack");
        generateNewSound(CRSoundEvents.MONK_HIT,"entity/monk/hit");
        generateNewSound(CRSoundEvents.MONK_REFLECT,"entity/monk/reflect");
        generateNewSound(CRSoundEvents.MONK_SKILL,"entity/monk/skill");
        generateNewSound(CRSoundEvents.MONK_DEATH,"entity/monk/death");
        generateNewSound(CRSoundEvents.KNIGHT_STEP,"entity/knight/step",4);
        generateNewSound(CRSoundEvents.MEGA_KNIGHT_ATTACK,"entity/mega_knight/attack",3);
        generateNewSound(CRSoundEvents.MEGA_KNIGHT_HIT,"entity/mega_knight/hit");
        generateNewSound(CRSoundEvents.MEGA_KNIGHT_PREPARE,"entity/mega_knight/prepare");
        generateNewSound(CRSoundEvents.MEGA_KNIGHT_JUMP,"entity/mega_knight/jump");
        generateNewSound(CRSoundEvents.MEGA_KNIGHT_HEAVY_HIT,"entity/mega_knight/heavy_hit");
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_STEP,"entity/mega_knight/evolution/step");
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_ATTACK,"entity/mega_knight/evolution/attack",5);
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_HIT,"entity/mega_knight/evolution/hit");
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_PREPARE,"entity/mega_knight/evolution/prepare");
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_JUMP,"entity/mega_knight/evolution/jump");
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_LAND,"entity/mega_knight/evolution/land");
        generateNewSound(CRSoundEvents.EVOLVED_MEGA_KNIGHT_HEAVY_HIT,"entity/mega_knight/evolution/heavy_hit");
        generateNewSound(CRSoundEvents.SKELETON_ATTACK,"entity/skeletons/attack");
        generateNewSound(CRSoundEvents.SKELETON_HIT,"entity/skeletons/hit",4);
        generateNewSound(CRSoundEvents.SKELETON_STEP,"entity/skeletons/step");
        generateNewSound(CRSoundEvents.GUARD_ATTACK,"entity/skeletons/guard/attack");
        generateNewSound(CRSoundEvents.GUARD_SHIELD_BREAK,"entity/skeletons/guard/shield_break");
        generateNewSound(CRSoundEvents.GUARD_STEP,"entity/skeletons/guard/step");
        generateNewSound(CRSoundEvents.GENERAL_DEATH,"entity/skeletons/general/death",2);
        generateNewSound(CRSoundEvents.SKELETON_SOUL_CHANGE,"entity/skeletons/soul/change");
        generateNewSound(CRSoundEvents.SKELETON_SOUL_HORN,"entity/skeletons/soul/horn");
        generateNewSound(CRSoundEvents.WITCH_ATTACK,"entity/witch/attack");
        generateNewSound(CRSoundEvents.WITCH_STEP,"entity/witch/step");
        generateNewSound(CRSoundEvents.WITCH_SUMMON,"entity/witch/summon");
        generateNewSound(CRSoundEvents.WITCH_MAGIC_HIT,"entity/witch/magic_ball/hit");
        generateNewSound(CRSoundEvents.EVOLVED_WITCH_ATTACK,"entity/witch/evolution/attack");
        generateNewSound(CRSoundEvents.EVOLVED_WITCH_SUMMON,"entity/witch/evolution/summon",5);
        generateNewSound(CRSoundEvents.GET_EVOLVED,"entity/get_evolved");
        generateNewSound(CRSoundEvents.RECRUIT_ATTACK,"entity/royal_recruits/attack");
        generateNewSound(CRSoundEvents.KNIGHT_HIT,"entity/knight/hit");
        generateNewSound(CRSoundEvents.BOMBER_ATTACK,"entity/bomber/attack");
        generateNewSound(CRSoundEvents.BOMBER_EXPLODE,"entity/bomber/explode");
        generateNewSound(CRSoundEvents.BOMBER_STEP,"entity/bomber/step");
        generateNewSound(CRSoundEvents.EVOLVED_BOMBER_STEP,"entity/bomber/evolution/step");
        generateNewSound(CRSoundEvents.BARBARIAN_STEP,"entity/barbarians/step",6);
        generateNewSound(CRSoundEvents.BARBARIAN_ATTACK,"entity/barbarians/attack",7);
        generateNewSound(CRSoundEvents.CARD_BARBARIANS_DEPLOY, "card/barbarians/deploy");
        generateNewSound(CRSoundEvents.CARD_BARBARIANS_EVOLVED_DEPLOY, "card/barbarians/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_BOMBER_DEPLOY, "card/bomber/deploy");
        generateNewSound(CRSoundEvents.CARD_BOMBER_EVOLVED_DEPLOY, "card/bomber/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_BOMBER_DEPLOY_END, "card/bomber/deploy_end");
        generateNewSound(CRSoundEvents.CARD_ELITE_BARBARIANS_DEPLOY, "card/elite_barbarians/deploy");
        generateNewSound(CRSoundEvents.CARD_GUARD_DEPLOY, "card/guard/deploy");
        generateNewSound(CRSoundEvents.CARD_ICE_SPIRIT_DEPLOY, "card/ice_spirit/deploy", 2);
        generateNewSound(CRSoundEvents.CARD_ICE_SPIRIT_EVOLVED_DEPLOY, "card/ice_spirit/evolved_deploy", 2);
        generateNewSound(CRSoundEvents.CARD_MEGA_KNIGHT_DEPLOY, "card/mega_knight/deploy");
        generateNewSound(CRSoundEvents.CARD_MEGA_KNIGHT_EVOLVED_DEPLOY, "card/mega_knight/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_MINI_PEKKA_DEPLOY, "card/mini_pekka/deploy");
        generateNewSound(CRSoundEvents.CARD_MINI_PEKKA_DEPLOY_END, "card/mini_pekka/deploy_end");
        generateNewSound(CRSoundEvents.CARD_MONK_DEPLOY, "card/monk/deploy");
        generateNewSound(CRSoundEvents.CARD_PEKKA_DEPLOY, "card/pekka/deploy");
        generateNewSound(CRSoundEvents.CARD_PEKKA_EVOLVED_DEPLOY, "card/pekka/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_PEKKA_DEPLOY_END, "card/pekka/deploy_end");
        generateNewSound(CRSoundEvents.CARD_PEKKA_EVOLVED_DEPLOY_END, "card/pekka/evolved_deploy_end");
        generateNewSound(CRSoundEvents.CARD_ROYAL_RECRUITS_DEPLOY, "card/royal_recruits/deploy");
        generateNewSound(CRSoundEvents.CARD_SKELETON_ARMY_DEPLOY, "card/skeleton_army/deploy");
        generateNewSound(CRSoundEvents.CARD_SKELETON_ARMY_EVOLVED_DEPLOY, "card/skeleton_army/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_SKELETONS_DEPLOY, "card/skeletons/deploy");
        generateNewSound(CRSoundEvents.CARD_SKELETONS_EVOLVED_DEPLOY, "card/skeletons/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_SUPER_MINI_PEKKA_DEPLOY, "card/super_mini_pekka/deploy");
        generateNewSound(CRSoundEvents.CARD_THREE_MUSKETEERS_DEPLOY, "card/three_musketeers/deploy");
        generateNewSound(CRSoundEvents.CARD_VALKYRIE_DEPLOY, "card/valkyrie/deploy");
        generateNewSound(CRSoundEvents.CARD_VALKYRIE_EVOLVED_DEPLOY, "card/valkyrie/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_VALKYRIE_DEPLOY_END, "card/valkyrie/deploy_end");
        generateNewSound(CRSoundEvents.CARD_WITCH_DEPLOY, "card/witch/deploy");
        generateNewSound(CRSoundEvents.CARD_WITCH_EVOLVED_DEPLOY, "card/witch/evolved_deploy");
        generateNewSound(CRSoundEvents.CARD_ZAPPIES_DEPLOY, "card/zappies/deploy");
    }

    public void generateNewSound(DeferredHolder<SoundEvent,SoundEvent> event, String baseSoundDirectory) {
        this.generateNewSound(event,baseSoundDirectory,1);
    }

    public void generateNewSound(DeferredHolder<SoundEvent, SoundEvent> event, String baseSoundDirectory, int numberOfSounds) {
        SoundDefinition definition = SoundDefinition.definition();
        for (int i = 1; i <= numberOfSounds; i++) {
            definition.with(SoundDefinition.Sound.sound(MineClash.prefix(baseSoundDirectory + (numberOfSounds > 1 ? i : "")), SoundDefinition.SoundType.SOUND));
        }
        this.add(event, definition);
    }
}
