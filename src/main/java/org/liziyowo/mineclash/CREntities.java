package org.liziyowo.mineclash;

import org.liziyowo.mineclash.entity.*;
import org.liziyowo.mineclash.entity.building.CrownTower;
import org.liziyowo.mineclash.entity.building.KingTower;
import org.liziyowo.mineclash.entity.building.Wall;
import org.liziyowo.mineclash.entity.mob.*;
import org.liziyowo.mineclash.entity.projectile.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = MineClash.MODID)
public class CREntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MineClash.MODID);

    public static final DeferredRegister<Item> SPAWN_EGGS = DeferredRegister.create(Registries.ITEM , MineClash.MODID);

    /**
     * @param name     生物名称
     * @param factory  实体构造器 (Mob::new)
     * @param category 类别 (MobCategory.CREATURE)
     * @param width    宽度
     * @param height   高度
     * @param primary  蛋的主色调 (Hex颜色)
     * @param secondary 蛋的斑点色调 (Hex颜色)
     */
    public static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> registerMobWithEgg(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, int primary, int secondary) {
        DeferredHolder<EntityType<?>, EntityType<T>> entity = registerEntity(name, factory, category, width, height);
        SPAWN_EGGS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(entity, primary, secondary, new Item.Properties()));
        return entity;
    }

    public static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> registerEntity(String name,EntityType.EntityFactory<T> factory,MobCategory category,float width,float height){
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.of(factory, category).sized(width, height).build(name));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<KnightZombie>> KNIGHT_ZOMBIE_ENTITY = registerMobWithEgg("knight_zombie",KnightZombie::new,MobCategory.MONSTER,0.72f,2.35f,0xffffff,0xffffff);
    public static final DeferredHolder<EntityType<?>,EntityType<ClashSkeleton>> SKELETON = registerMobWithEgg("skeleton", ClashSkeleton::new,MobCategory.MISC,0.48f,1.6f,12698049,4802889);
    public static final DeferredHolder<EntityType<?>,EntityType<RoyalRecruits>> ROYAL_RECRUITS = registerMobWithEgg("royal_recruits",RoyalRecruits::new,MobCategory.MONSTER,0.7f,2.25f,0x808080,0xb35c44);
    public static final DeferredHolder<EntityType<?>,EntityType<IceSpirit>> ICE_SPIRIT = registerMobWithEgg("ice_spirit",IceSpirit::new,MobCategory.MISC,1.0f,1.5f,14283506,8496292);
    public static final DeferredHolder<EntityType<?>,EntityType<EliteMusketeer>> ELITE_MUSKETEER = registerMobWithEgg("elite_musketeer", EliteMusketeer::new,MobCategory.MISC,0.6f,2.05f,0x4e45ac,0xac5cd0);
    public static final DeferredHolder<EntityType<?>,EntityType<Zappies>> ZAPPIES = registerMobWithEgg("zappies",Zappies::new,MobCategory.MISC,1.0f,1.3f,0xbdc3c7,0xe0f7fA);
    public static final DeferredHolder<EntityType<?>,EntityType<Pekka>> PEKKA = registerMobWithEgg("pekka",Pekka::new,MobCategory.MISC,1.0f,2.55f,0x445073,0xab44d8);
    public static final DeferredHolder<EntityType<?>,EntityType<MiniPekka>> MINI_PEKKA = registerMobWithEgg("mini_pekka",MiniPekka::new,MobCategory.MISC,0.9f,1.5f,0x445073,0x7beef8);
    public static final DeferredHolder<EntityType<?>,EntityType<SuperMiniPekka>> SUPER_MINI_PEKKA = registerMobWithEgg("super_mini_pekka",SuperMiniPekka::new,MobCategory.MISC,0.9f,1.2f,0x445073,0x7beef8);
    public static final DeferredHolder<EntityType<?>,EntityType<Golem>> GOLEM = registerMobWithEgg("golem",Golem::new,MobCategory.MISC,2.0f,2.5f,0xffffff,0xffffff);
    public static final DeferredHolder<EntityType<?>,EntityType<Valkyrie>> VALKYRIE = registerMobWithEgg("valkyrie",Valkyrie::new,MobCategory.MISC,0.6f,1.95f,0x81443c,0xd73417);
    public static final DeferredHolder<EntityType<?>,EntityType<Monk>> MONK = registerMobWithEgg("monk",Monk::new,MobCategory.MISC,0.6f,2.05f,0xf2be45,0x2add9c);
    public static final DeferredHolder<EntityType<?>,EntityType<MegaKnight>> MEGA_KNIGHT = registerMobWithEgg("mega_knight",MegaKnight::new,MobCategory.MISC,1.25f,2.5f,0x808080,0x3d3b4f);
    public static final DeferredHolder<EntityType<?>,EntityType<Guard>> GUARD = registerMobWithEgg("guard", Guard::new,MobCategory.MISC,0.48f,1.6f,12698049,4802889);
    public static final DeferredHolder<EntityType<?>,EntityType<SkeletonServant>> SKELETON_SERVANT = registerEntity("skeleton_servant", SkeletonServant::new,MobCategory.MISC,0.48f,1.6f);
    public static final DeferredHolder<EntityType<?>,EntityType<SkeletonGeneral>> SKELETON_GENERAL = registerMobWithEgg("skeleton_general", SkeletonGeneral::new,MobCategory.MISC,0.53f,1.76f,12698049,4802889);
    public static final DeferredHolder<EntityType<?>,EntityType<ClashWitch>> WITCH = registerMobWithEgg("witch",ClashWitch::new,MobCategory.MISC,0.8f,2.4f,0xffffff,0xffffff);
    public static final DeferredHolder<EntityType<?>,EntityType<Bomber>> BOMBER = registerMobWithEgg("bomber",Bomber::new,MobCategory.MISC,0.6f,1.6f,0x7a5cc4,0x3b3b3b);
    public static final DeferredHolder<EntityType<?>,EntityType<Barbarian>> BARBARIAN = registerMobWithEgg("barbarian",Barbarian::new,MobCategory.MISC,0.6f,2.0f,0x8b4513,0xffd700);
    public static final DeferredHolder<EntityType<?>,EntityType<EliteBarbarian>> ELITE_BARBARIAN = registerMobWithEgg("elite_barbarian",EliteBarbarian::new,MobCategory.MISC,0.6f,2.0f,0x8b4513,0xffd700);

    public static final DeferredHolder<EntityType<?>,EntityType<HoglinRider>> HOGLIN_RIDER = ENTITY_TYPES.register("hoglin_rider",() -> EntityType.Builder.of(HoglinRider::new,MobCategory.MONSTER).sized(0.7f,2.25f).build("hoglin_rider"));

    public static final DeferredHolder<EntityType<?>,EntityType<WizardFireball>> WIZARD_FIREBALL = ENTITY_TYPES.register("wizard_fire_ball",() -> EntityType.Builder.<WizardFireball>of(WizardFireball::new,MobCategory.MISC).sized(0.4f,0.4f).build("wizard_fireball"));
    public static final DeferredHolder<EntityType<?>,EntityType<CustomArrow>> CUSTOM_ARROW = ENTITY_TYPES.register("custom_arrow",() -> EntityType.Builder.of(CustomArrow::new,MobCategory.MISC).sized(0.2f,0.2f).build("custom_arrow"));
    public static final DeferredHolder<EntityType<?>,EntityType<MusketBullet>> MUSKET_BULLET = registerEntity("musket_bullet",MusketBullet::new,MobCategory.MISC,0.4f,0.4f);
    public static final DeferredHolder<EntityType<?>,EntityType<Tornado>> TORNADO = registerEntity("valkyrie_tornado",Tornado::new,MobCategory.MISC,0.0f,0.0f);
    public static final DeferredHolder<EntityType<?>,EntityType<MonkHand>> MONK_HAND = registerEntity("monk_hand",MonkHand::new,MobCategory.MISC,0.4f,0.4f);
    public static final DeferredHolder<EntityType<?>,EntityType<MagicBall>> MAGIC_BALL = registerEntity("magic_ball",MagicBall::new,MobCategory.MISC,0.4f,0.4f);

    public static final DeferredHolder<EntityType<?>,EntityType<Butterfly>> BUTTERFLY = registerEntity("butterfly",Butterfly::new,MobCategory.MISC,0.25f,0.25f);
    public static final DeferredHolder<EntityType<?>,EntityType<Soulmote>> SOULMOTE = registerEntity("soulmote",Soulmote::new,MobCategory.MISC,0.3f,0.3f);
    public static final DeferredHolder<EntityType<?>,EntityType<SkeletonBomb>> BOMB = registerEntity("bomb", SkeletonBomb::new,MobCategory.MISC,0.5f,0.5f);
    public static final DeferredHolder<EntityType<?>,EntityType<IceBlast>> ICE_BLAST = registerEntity("ice_blast",IceBlast::new,MobCategory.MISC,0.0f,0.0f);

    public static final DeferredHolder<EntityType<?>,EntityType<CrownTower>> CROWN_TOWER = ENTITY_TYPES.register("crown_tower",() -> EntityType.Builder.of(CrownTower::new,MobCategory.MISC).sized(3.5f,4.0f).build("crown_tower"));
    public static final DeferredHolder<EntityType<?>,EntityType<KingTower>> KING_TOWER = ENTITY_TYPES.register("king_tower",() -> EntityType.Builder.of(KingTower::new,MobCategory.MISC).sized(5.5f,4.0f).build("king_tower"));
    public static final DeferredHolder<EntityType<?>,EntityType<TowerPrincess>> TOWER_PRINCESS = ENTITY_TYPES.register("tower_princess",() -> EntityType.Builder.of(TowerPrincess::new,MobCategory.MISC).sized(0.6f,1.95f).build("tower_princess"));
    public static final DeferredHolder<EntityType<?>,EntityType<Wall>> WALL = ENTITY_TYPES.register("wall",() -> EntityType.Builder.of(Wall::new,MobCategory.MISC).sized(1.0f,4.0f).build("wall"));

    @SubscribeEvent
    public static void registerEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(KNIGHT_ZOMBIE_ENTITY.get(), KnightZombie.createAttributes().build());
        event.put(SKELETON.get(), AbstractClashSkeleton.createSkeletonAttributes().build());
        event.put(SKELETON_SERVANT.get(), AbstractClashSkeleton.createSkeletonAttributes().build());
        event.put(ROYAL_RECRUITS.get(), RoyalRecruits.createAttributes().build());
        event.put(HOGLIN_RIDER.get(),HoglinRider.createAttributes().build());
        event.put(CROWN_TOWER.get(), CrownTower.createAttributes().build());
        event.put(TOWER_PRINCESS.get(), TowerPrincess.createAttributes().build());
        event.put(WALL.get(), Wall.createAttributes().build());
        event.put(KING_TOWER.get(), KingTower.createAttributes().build());
        event.put(ICE_SPIRIT.get(), IceSpirit.createAttributes().build());
        event.put(ELITE_MUSKETEER.get(), EliteMusketeer.createAttributes().build());
        event.put(ZAPPIES.get(), Zappies.createAttributes().build());
        event.put(PEKKA.get(), Pekka.createAttributes().build());
        event.put(MINI_PEKKA.get(), MiniPekka.createAttributes().build());
        event.put(GOLEM.get(), Golem.createAttributes().build());
        event.put(VALKYRIE.get(), Valkyrie.createAttributes().build());
        event.put(MONK.get(), Monk.createAttributes().build());
        event.put(MEGA_KNIGHT.get(), MegaKnight.createAttributes().build());
        event.put(GUARD.get(),Guard.createAttributes().build());
        event.put(SUPER_MINI_PEKKA.get(),SuperMiniPekka.createAttributes().build());
        event.put(SKELETON_GENERAL.get(),AbstractClashSkeleton.createSkeletonAttributes().build());
        event.put(WITCH.get(),ClashWitch.createAttributes().build());
        event.put(BOMBER.get(), Bomber.createAttributes().build());
        event.put(BARBARIAN.get(), Barbarian.createAttributes().build());
        event.put(ELITE_BARBARIAN.get(), EliteBarbarian.createAttributes().build());
    }
}