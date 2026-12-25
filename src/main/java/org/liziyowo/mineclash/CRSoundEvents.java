package org.liziyowo.mineclash;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public class CRSoundEvents {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, MineClash.MODID);

    public static final RegistryObject<SoundEvent> THREE_MUSKETEERS_ATTACK = createEvent("entity.three_musketeers.attack");
    public static final RegistryObject<SoundEvent> THREE_MUSKETEERS_FIRE = createEvent("entity.three_musketeers.fire");
    public static final RegistryObject<SoundEvent> MUSKET_RELOAD = createEvent("entity.musket.reload");
    public static final RegistryObject<SoundEvent> KNIGHT_SHIELD = createEvent(  "entity.knight.shield");
    public static final RegistryObject<SoundEvent> RECRUITS_SHIELD_BREAK = createEvent("entity.royal_recruits.shield_break");
    public static final RegistryObject<SoundEvent> RECRUITS_CHARGE = createEvent("entity.royal_recruits.charge");
    public static final RegistryObject<SoundEvent> SPIRITS_ATTACK = createEvent("entity.spirits.attack");
    public static final RegistryObject<SoundEvent> ICE_SPIRIT_EXPLODE = createEvent(  "entity.spirits.ice.explode");
    public static final RegistryObject<SoundEvent> ICE_SPIRIT_DEATH = createEvent("entity.spirits.ice.death");
    public static final RegistryObject<SoundEvent> ZAPPIES_DEATH = createEvent("entity.zappies.death");
    public static final RegistryObject<SoundEvent> ZAP_ATTACK = createEvent("entity.zap.attack");
    public static final RegistryObject<SoundEvent> NEWSPAPER_RIP = createEvent("entity.newspaper_zombie.paperrip");
    public static final RegistryObject<SoundEvent> NEWSPAPER_RAGE = createEvent("entity.newspaper_zombie.rage");
    public static final RegistryObject<SoundEvent> NEWSPAPER_ENRAGE = createEvent("entity.newspaper_zombie.enrage");
    public static final RegistryObject<SoundEvent> PEKKA_ATTACK = createEvent("entity.pekka.attack");
    public static final RegistryObject<SoundEvent> PEKKA_HIT = createEvent("entity.pekka.hit");
    public static final RegistryObject<SoundEvent> PEKKA_DEATH = createEvent("entity.pekka.death");
    public static final RegistryObject<SoundEvent> PEKKA_STEP = createEvent("entity.pekka.step");
    public static final RegistryObject<SoundEvent> EVOLVED_PEKKA_ATTACK = createEvent("entity.evolved_pekka.attack");
    public static final RegistryObject<SoundEvent> EVOLVED_PEKKA_HIT = createEvent("entity.evolved_pekka.hit");
    public static final RegistryObject<SoundEvent> EVOLVED_PEKKA_HEAL = createEvent("entity.evolved_pekka.heal");
    public static final RegistryObject<SoundEvent> EVOLVED_PEKKA_STEP = createEvent("entity.evolved_pekka.step");
    public static final RegistryObject<SoundEvent> MINI_PEKKA_ATTACK = createEvent("entity.mini_pekka.attack");
    public static final RegistryObject<SoundEvent> MINI_PEKKA_HIT = createEvent("entity.mini_pekka.hit");
    public static final RegistryObject<SoundEvent> MINI_PEKKA_STEP = createEvent("entity.mini_pekka.step");
    public static final RegistryObject<SoundEvent> HERO_MINI_PEKKA_BOOST = createEvent("entity.hero_mini_pekka.boost");
    public static final RegistryObject<SoundEvent> HERO_MINI_PEKKA_SKILL = createEvent("entity.hero_mini_pekka.skill");
    public static final RegistryObject<SoundEvent> SUPER_MINI_PEKKA_ATTACK = createEvent("entity.super_mini_pekka.attack");
    public static final RegistryObject<SoundEvent> GOLEM_ATTACK = createEvent("entity.golem.attack");
    public static final RegistryObject<SoundEvent> GOLEM_HIT = createEvent("entity.golem.hit");
    public static final RegistryObject<SoundEvent> GOLEM_STEP = createEvent("entity.golem.step");
    public static final RegistryObject<SoundEvent> GOLEM_DEATH = createEvent("entity.golem.death");
    public static final RegistryObject<SoundEvent> VALKYRIE_ATTACK = createEvent("entity.valkyrie.attack");
    public static final RegistryObject<SoundEvent> VALKYRIE_HIT = createEvent("entity.valkyrie.hit");
    public static final RegistryObject<SoundEvent> VALKYRIE_STEP = createEvent("entity.valkyrie.step");
    public static final RegistryObject<SoundEvent> EVOLVED_VALKYRIE_ATTACK = createEvent("entity.evolved_valkyrie.attack");
    public static final RegistryObject<SoundEvent> MONK_ATTACK = createEvent("entity.monk.attack");
    public static final RegistryObject<SoundEvent> MONK_HIT = createEvent("entity.monk.hit");
    public static final RegistryObject<SoundEvent> MONK_REFLECT = createEvent("entity.monk.reflect");
    public static final RegistryObject<SoundEvent> MONK_SKILL = createEvent("entity.monk.skill");
    public static final RegistryObject<SoundEvent> MONK_DEATH = createEvent("entity.monk.death");
    public static final RegistryObject<SoundEvent> KNIGHT_STEP = createEvent("entity.knight.step");
    public static final RegistryObject<SoundEvent> MEGA_KNIGHT_ATTACK = createEvent("entity.mega_knight.attack");
    public static final RegistryObject<SoundEvent> MEGA_KNIGHT_HIT = createEvent("entity.mega_knight.hit");
    public static final RegistryObject<SoundEvent> MEGA_KNIGHT_PREPARE = createEvent("entity.mega_knight.prepare");
    public static final RegistryObject<SoundEvent> MEGA_KNIGHT_JUMP = createEvent("entity.mega_knight.jump");
    public static final RegistryObject<SoundEvent> MEGA_KNIGHT_HEAVY_HIT = createEvent("entity.mega_knight.heavy_hit");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_STEP = createEvent("entity.evolved_mega_knight.step");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_ATTACK = createEvent("entity.evolved_mega_knight.attack");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_HIT = createEvent("entity.evolved_mega_knight.hit");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_PREPARE = createEvent("entity.evolved_mega_knight.prepare");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_JUMP = createEvent("entity.evolved_mega_knight.jump");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_HEAVY_HIT = createEvent("entity.evolved_mega_knight.heavy_hit");
    public static final RegistryObject<SoundEvent> EVOLVED_MEGA_KNIGHT_LAND = createEvent("entity.evolved_mega_knight.land");
    public static final RegistryObject<SoundEvent> SKELETON_ATTACK = createEvent("entity.skeleton.attack");
    public static final RegistryObject<SoundEvent> SKELETON_HIT = createEvent("entity.skeleton.hit");
    public static final RegistryObject<SoundEvent> SKELETON_STEP = createEvent("entity.skeleton.step");
    public static final RegistryObject<SoundEvent> GUARD_ATTACK = createEvent("entity.guard.attack");
    public static final RegistryObject<SoundEvent> GUARD_SHIELD_BREAK = createEvent("entity.guard.shield_break");
    public static final RegistryObject<SoundEvent> GUARD_STEP = createEvent("entity.guard.step");
    public static final RegistryObject<SoundEvent> GENERAL_DEATH = createEvent("entity.general_gerry.death");
    public static final RegistryObject<SoundEvent> SKELETON_SOUL_CHANGE = createEvent("entity.skeleton.change");
    public static final RegistryObject<SoundEvent> SKELETON_SOUL_HORN = createEvent("entity.skeleton.horn");
    public static final RegistryObject<SoundEvent> WITCH_ATTACK = createEvent("entity.witch.attack");
    public static final RegistryObject<SoundEvent> WITCH_STEP = createEvent("entity.witch.step");
    public static final RegistryObject<SoundEvent> WITCH_SUMMON = createEvent("entity.witch.summon");
    public static final RegistryObject<SoundEvent> EVOLVED_WITCH_ATTACK = createEvent("entity.evolved_witch.attack");
    public static final RegistryObject<SoundEvent> WITCH_MAGIC_HIT = createEvent("entity.witch.hit");
    public static final RegistryObject<SoundEvent> EVOLVED_WITCH_SUMMON = createEvent("entity.evolved_witch.summon");
    public static final RegistryObject<SoundEvent> GET_EVOLVED = createEvent("entity.get_evolved");
    public static final RegistryObject<SoundEvent> RECRUIT_ATTACK = createEvent("entity.royal_recruit.attack");
    public static final RegistryObject<SoundEvent> KNIGHT_HIT = createEvent("entity.knight.hit");
    public static final RegistryObject<SoundEvent> BOMBER_ATTACK = createEvent("entity.bomber.attack");
    public static final RegistryObject<SoundEvent> BOMBER_EXPLODE = createEvent("entity.bomber.explode");
    public static final RegistryObject<SoundEvent> BOMBER_STEP = createEvent("entity.bomber.step");
    public static final RegistryObject<SoundEvent> EVOLVED_BOMBER_STEP = createEvent("entity.bomber.evolution.step");
    public static final RegistryObject<SoundEvent> BARBARIAN_STEP = createEvent("entity.barbarian.step");
    public static final RegistryObject<SoundEvent> BARBARIAN_ATTACK = createEvent("entity.barbarian.attack");


    private static RegistryObject<SoundEvent> createEvent(String sound) {
        return SOUND_EVENTS.register(sound, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MineClash.MODID,sound)));
    }
}
